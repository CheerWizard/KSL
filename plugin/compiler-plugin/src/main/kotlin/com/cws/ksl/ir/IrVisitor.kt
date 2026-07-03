package com.cws.ksl.ir

import com.cws.ksl.ComputeShader
import com.cws.ksl.FragmentShader
import com.cws.ksl.Location
import com.cws.ksl.VertexShader
import com.cws.ksl.core.KslConfigs
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.KslSourceLocation
import com.cws.ksl.core.KslValidator
import com.cws.ksl.core.ShaderCompileException
import com.cws.ksl.core.scopes.ComputeScope
import com.cws.ksl.core.scopes.FragmentScope
import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.LoopScope
import com.cws.ksl.core.scopes.ShaderScope
import com.cws.ksl.core.scopes.StatementScope
import com.cws.ksl.core.scopes.SwitchScope
import com.cws.ksl.core.scopes.VertexScope
import com.cws.ksl.core.spirv.SpirvCompiler
import com.cws.ksl.core.translation.GLSLTranslator
import com.cws.ksl.core.translation.MSLTranslator
import com.cws.ksl.core.translation.ShaderLanguage
import com.cws.ksl.core.translation.Translator
import com.cws.ksl.core.translation.WGSLTranslator
import com.cws.ksl.core.types.Builtin
import com.cws.ksl.core.types.ShaderType
import com.cws.ksl.core.types.Type
import com.cws.ksl.plugin.KslCompilerConfigs
import org.jetbrains.kotlin.DeprecatedForRemovalCompilerApi
import org.jetbrains.kotlin.backend.jvm.ir.constantValue
import org.jetbrains.kotlin.ir.IrElement
import org.jetbrains.kotlin.ir.IrFileEntry
import org.jetbrains.kotlin.ir.IrStatement
import org.jetbrains.kotlin.ir.declarations.*
import org.jetbrains.kotlin.ir.expressions.*
import org.jetbrains.kotlin.ir.symbols.IrValueSymbol
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.*
import org.jetbrains.kotlin.ir.util.*
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid

enum class ShaderStage(val typeName: String?) {
    Vertex(VertexShader::class.simpleName),
    Fragment(FragmentShader::class.simpleName),
    Compute(ComputeShader::class.simpleName),
    Helper(null);

    companion object {

        fun fromFqn(fqn: String): ShaderStage? = entries.find {
            it.typeName != null && fqn.contains(it.typeName)
        }

    }
}

data class Expr(val str: String, val type: Type)

class IrVisitor(
    private val configs: KslConfigs,
) : IrVisitorVoid() {

    val glslOutputs = mutableMapOf<String, String>()
    val spirvOutputs = mutableMapOf<String, ByteArray>()
    val wgslOutputs = mutableMapOf<String, String>()
    val mslOutputs  = mutableMapOf<String, String>()

    private val validator = KslValidator(configs)
    private val typeMapper = IrTypeMapper()
    private val spirvCompiler = SpirvCompiler()

    private val emittedClasses = mutableSetOf<String>()
    private val inputParamTypes = mutableMapOf<IrValueSymbol, Type>()

    private var currentFileEntry: IrFileEntry? = null
    private var currentElement: IrElement? = null

    // emitted IR fields for shader
    private val constants = mutableListOf<IrField>()
    private val uniformBuffers = mutableListOf<IrField>()
    private val storageBuffers = mutableListOf<IrField>()
    private val sampler = mutableListOf<IrField>()
    private val samplerShadow = mutableListOf<IrField>()
    private val texture1 = mutableListOf<IrField>()
    private val texture2 = mutableListOf<IrField>()
    private val texture3 = mutableListOf<IrField>()
    private val texture2Array = mutableListOf<IrField>()
    private val textureCube = mutableListOf<IrField>()
    private val textureCubeArray = mutableListOf<IrField>()
    private val textureMultisample = mutableListOf<IrField>()

    private val translators = configs.languages.associateWith {
        when (it) {
            ShaderLanguage.GLSL -> GLSLTranslator()
            ShaderLanguage.WGSL -> WGSLTranslator()
            ShaderLanguage.MSL -> MSLTranslator()
        }
    }

    private val kotlinCastMap = mapOf(
        "toFloat"  to Type.Float,
        "toInt"    to Type.Int,
        "toUInt"   to Type.UInt,
        "toDouble" to Type.Float,
        "toLong"   to Type.Int,
        "toULong"  to Type.UInt,
    )

    override fun visitFile(declaration: IrFile) {
        currentFileEntry = declaration.fileEntry
        updateSourceLocation()
        super.visitFile(declaration)
    }

    override fun visitElement(element: IrElement) {
        currentElement = element
        updateSourceLocation()
        element.acceptChildrenVoid(this)
    }

    private fun updateSourceLocation() {
        currentElement?.let { element ->
            currentFileEntry?.let { fileEntry ->
                val line = fileEntry.getLineNumber(element.startOffset) + 1
                val column = fileEntry.getColumnNumber(element.startOffset)
                val file = fileEntry.name.substringAfterLast("/")
                KslLogger.sourceLocation = KslSourceLocation(
                    file = file,
                    line = line,
                    column = column,
                )
            }
        }
    }

    override fun visitClass(declaration: IrClass) {
        if (!declaration.hasAnnotation(typeMapper.shader)) {
            super.visitClass(declaration)
            return
        }

        val stage = declaration.shaderStage() ?: run {
            super.visitClass(declaration)
            return
        }

        translators.forEach { (language, translator) ->
            emittedClasses.clear()

            val shaderScope = when (stage) {
                ShaderStage.Vertex   -> VertexScope()
                ShaderStage.Fragment -> FragmentScope()
                ShaderStage.Compute  -> ComputeScope()
                ShaderStage.Helper   -> return@forEach
            }

            val source = validator.withNewScope(shaderScope) {
                emitShaderClass(declaration, stage, translator)
            }

            val name = declaration.name.asString()

            when (language) {
                ShaderLanguage.GLSL -> {
                    glslOutputs[name] = source
                    if (configs.spirv) {
                        spirvCompiler.compile(
                            shaderType = stage.toShaderType(),
                            shaderName = name,
                            entryPoint = "main",
                            source = source,
                        )?.let { spirvBytes ->
                            spirvOutputs[name] = spirvBytes
                        }
                    }
                }
                ShaderLanguage.WGSL -> wgslOutputs[name] = source
                ShaderLanguage.MSL  -> mslOutputs[name]  = source
            }
        }
    }

    private fun emitResourceField(
        owner: IrClass,
        field: IrField,
    ) {
        when {
            owner.hasAnnotation(typeMapper.uniformBuffer) -> uniformBuffers.add(field)
            owner.hasAnnotation(typeMapper.storageBuffer) -> storageBuffers.add(field)
            else -> when (field.type.toTypeOrNull()) {
                is Type.Primitive, is Type.Vector, is Type.Matrix -> constants.add(field)
                else -> {}
            }
        }

        when (owner.defaultType.toType()) {
            is Type.Sampler -> sampler.add(field)
            is Type.SamplerShadow -> samplerShadow.add(field)
            is Type.Texture1 -> texture1.add(field)
            is Type.Texture2 -> texture2.add(field)
            is Type.Texture3 -> texture3.add(field)
            is Type.Texture2Array -> texture2Array.add(field)
            is Type.TextureCube -> textureCube.add(field)
            is Type.TextureCubeArray -> textureCubeArray.add(field)
            is Type.TextureMultisample -> textureMultisample.add(field)
            else -> {}
        }
    }

    private fun clearResourceFields() {
        constants.clear()
        uniformBuffers.clear()
        storageBuffers.clear()
        sampler.clear()
        samplerShadow.clear()
        texture1.clear()
        texture2.clear()
        texture3.clear()
        texture2Array.clear()
        textureCube.clear()
        textureCubeArray.clear()
        textureMultisample.clear()
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun emitShaderClass(
        declaration: IrClass,
        stage: ShaderStage,
        translator: Translator,
    ): String {
        val fqn = declaration.fqNameWhenAvailable?.asString() ?: return ""
        if (!emittedClasses.add(fqn)) return ""

        val functions = mutableListOf<IrSimpleFunction>()
        val shaders = mutableListOf<IrField>()

        declaration.declarations
            .forEach { decl ->
                when (decl) {
                    is IrSimpleFunction -> {
                        if (!decl.isFakeOverride && decl.body != null) {
                            functions.add(decl)
                        }
                    }
                    is IrField -> {
                        decl.type.classOrNull?.owner?.let { owner ->
                            if (owner.hasAnnotation(typeMapper.shader)) {
                                shaders.add(decl)
                            } else {
                                emitResourceField(owner, decl)
                            }
                        }
                    }
                    // K2 may store val properties as IrProperty with a backing IrField
                    is IrProperty -> {
                        decl.backingField?.let { field ->
                            field.type.classOrNull?.owner?.let { owner ->
                                if (owner.hasAnnotation(typeMapper.shader)) {
                                    shaders.add(field)
                                } else {
                                    emitResourceField(owner, field)
                                }
                            }
                        }
                    }
                }
            }

        val superType = declaration.superTypes.firstOrNull() as? IrSimpleType
        val typeArgs  = superType?.arguments

        val input = (typeArgs?.getOrNull(0) as? IrSimpleType)
            ?.classOrNull?.owner?.takeIf {
                it.hasAnnotation(typeMapper.shaderInput) || it.hasAnnotation(typeMapper.shaderOutput)
            }

        val inputDecl = input?.let {
            emitIoStruct(it, stage, Type.Stage.Mode.Input, translator)
        }

        val output = (typeArgs?.getOrNull(1) as? IrSimpleType)
            ?.classOrNull?.owner?.takeIf {
                it.hasAnnotation(typeMapper.shaderInput) || it.hasAnnotation(typeMapper.shaderOutput)
            }

        val outputDecl = output?.let {
            emitIoStruct(it, stage, Type.Stage.Mode.Output, translator)
        }

        return buildString {
            // Header
            appendLine(
                validator.withScope<ShaderScope> {
                    translator.header(stage.toShaderType(), declaration.name.asString())
                }
            )

            // I/O structs
            inputDecl?.let  { appendLine(it) }
            outputDecl?.let { appendLine(it) }

            // Uniform Buffer
            uniformBuffers.forEach { field ->
                appendLine(emitResource<Type.UniformBuffer>(field.type.classOrNull!!.owner) {
                    translator.uniformBuffer(field.name.asString(), it)
                })
            }

            // Storage Buffer
            storageBuffers.forEach { field ->
                appendLine(emitResource<Type.StorageBuffer>(field.type.classOrNull!!.owner) {
                    translator.storageBuffer(field.name.asString(), it)
                })
            }

            // Sampler
            sampler.forEach { field ->
                appendLine(emitResource<Type.Sampler>(field) {
                    translator.samplerDeclare(field.name.asString(), it)
                })
            }

            // Sampler Shadow
            samplerShadow.forEach { field ->
                appendLine(emitResource<Type.SamplerShadow>(field) {
                    translator.samplerDeclare(field.name.asString(), it)
                })
            }

            // Texture1
            texture1.forEach { field ->
                appendLine(emitResource<Type.Texture1>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture2
            texture2.forEach { field ->
                appendLine(emitResource<Type.Texture2>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture3
            texture3.forEach { field ->
                appendLine(emitResource<Type.Texture3>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture2Array
            texture2Array.forEach { field ->
                appendLine(emitResource<Type.Texture2Array>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureCube
            textureCube.forEach { field ->
                appendLine(emitResource<Type.TextureCube>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureCubeArray
            textureCubeArray.forEach { field ->
                appendLine(emitResource<Type.TextureCubeArray>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureMultisample
            textureMultisample.forEach { field ->
                appendLine(emitResource<Type.TextureMultisample>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Constants
            constants.forEach { field ->
                field.constantValue(translator)?.let { constValue ->
                    appendLine(
                        validator.withCurrentShader {
                            translator.const(field.type.toType(), field.name.asString(), constValue)
                        }
                    )
                }
            }

            appendLine()
            clearResourceFields()

            // Shader includes
            shaders.forEach { field ->
                append(emitShaderClass(field.type.classOrNull!!.owner, ShaderStage.Helper, translator))
            }

            // Function declarations
            functions.forEach {
                appendLine(emitFunction(declaration, input, output, it, stage, translator))
            }
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private inline fun <reified T : Type> emitResource(
        declaration: IrClass,
        block: ShaderScope.(T) -> String,
    ): String {
        return validator.withCurrentShader {
            val type = typeMapper.map(declaration.defaultType)
            if (type is T) block(type) else ""
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private inline fun <reified T : Type> emitResource(
        field: IrField,
        block: ShaderScope.(T) -> String,
    ): String {
        return validator.withCurrentShader {
            val type = typeMapper.map(field)
            if (type is T) block(type) else ""
        }
    }

    private fun emitFunction(
        clazz: IrClass,
        input: IrClass?,
        output: IrClass?,
        fn: IrSimpleFunction,
        stage: ShaderStage,
        translator: Translator
    ): String {
        return if (fn.name.asString() == "main") {
            emitMain(clazz, input, output, fn, stage, translator)
        } else {
            emitHelperFunction(fn, translator)
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun emitMain(
        clazz: IrClass,
        input: IrClass?,
        output: IrClass?,
        fn: IrSimpleFunction,
        stage: ShaderStage,
        translator: Translator
    ): String {
        val inputParam = fn.valueParameters.firstOrNull()
        if (inputParam != null) {
            val inputClass = inputParam.type.classOrNull?.owner
            if (inputClass != null &&
                (inputClass.hasAnnotation(typeMapper.shaderInput) || inputClass.hasAnnotation(typeMapper.shaderOutput))) {
                // Override type in the scope so fieldAccess sees Mode.Input
                // Store the corrected type for this parameter
                inputParamTypes[inputParam.symbol] =
                    Type.Stage(inputClass.name.asString(), emptyArray(), Type.Stage.Mode.Input)
            }
        }

        val body = validator.withNewScope(FunctionScope()) {
            fn.body!!.statements.joinToString("\n") { "    " + emitStatement(it, translator) }
        }

        return when (stage) {
            ShaderStage.Vertex -> validator.withScope<VertexScope> {
                translator.vertexMain(input?.name?.asString(), output?.name?.asString(), body)
            }
            ShaderStage.Fragment -> validator.withScope<FragmentScope> {
                translator.fragmentMain(input?.name?.asString(), output?.name?.asString(), body)
            }
            ShaderStage.Compute -> validator.withScope<ComputeScope> {
                val workgroupSize = clazz.fields.find {
                    it.name.asString() == ComputeShader::workgroupSize.name
                }?.constantValue()?.value as? Int ?: ComputeShader.DEFAULT_WORKGROUP_SIZE
                translator.computeMain(workgroupSize, body)
            }
            ShaderStage.Helper -> emitHelperFunction(fn, translator)
        }
    }

    @OptIn(DeprecatedForRemovalCompilerApi::class)
    private fun emitHelperFunction(fn: IrSimpleFunction, translator: Translator): String {
        val returnType = fn.returnType.toType()

        val params = fn.valueParameters.joinToString(", ") { p ->
            validator.withCurrentShader {
                translator.param(p.type.toType(), p.name.asString())
            }
        }

        val body = validator.withNewScope(FunctionScope()) {
            fn.body!!.statements.joinToString("\n") { "    " + emitStatement(it, translator) }
        }

        return validator.withCurrentShader {
            translator.function(returnType, fn.name.asString(), params, body)
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun emitStatement(statement: IrStatement, translator: Translator): String = when (statement) {
        is IrVariable -> {
            val type = statement.type.toType()
            val init = statement.initializer?.let { emitExpr(it, translator).str }
            validator.withCurrentFunction {
                translator.declare(type, statement.name.asString(), init)
            }
        }

        is IrReturn -> {
            val value = statement.value

            if (value is IrConstructorCall) {
                val returnClass = value.type.classOrNull?.owner
                if (returnClass?.hasAnnotation(typeMapper.shaderOutput) == true) {
                    val fields = returnClass.declarations.filterIsInstance<IrProperty>()
                    val fieldNames = fields.map { it.name.asString() }
                    val args = (0 until value.valueArgumentsCount)
                        .map { value.getValueArgument(it)?.let { a -> emitExpr(a, translator).str } ?: "" }
                    return validator.withCurrentFunction {
                        translator.returnOutput(returnClass.name.asString(), args, fieldNames)
                    }
                }
            }

            if (value.type.isUnit()) {
                validator.withCurrentFunction { translator.returnVoid() }
            } else {
                validator.withCurrentFunction { translator.returnValue(emitExpr(value, translator).str) }
            }
        }

        is IrWhen -> if (statement.origin != null) {
            validator.withNewScope(SwitchScope()) { emitSwitch(statement, translator) }
        } else {
            validator.withNewScope(StatementScope()) { emitWhen(statement, translator) }
        }

        is IrWhileLoop -> validator.withNewScope(LoopScope()) {
            val cond = emitExpr(statement.condition, translator).str
            val body = statement.body?.let { "    " + emitStatement(it, translator) } ?: ""
            "while ($cond) {\n$body\n}"
        }

        is IrBreak -> {
            validator.requireScope<LoopScope>("break")
            "break;"
        }

        is IrContinue -> {
            validator.requireScope<LoopScope>("continue")
            "continue;"
        }

        is IrBlock -> {
            val inner = statement.statements
            // Kotlin for(i in range) desugars to [IrVariable iterator, IrWhileLoop]
            if (inner.size == 2 && inner[1] is IrWhileLoop) {
                val init = emitStatement(inner[0], translator).trimEnd(';', ' ', '\n')
                val loop = inner[1] as IrWhileLoop
                validator.withNewScope(LoopScope()) {
                    val cond = emitExpr(loop.condition, translator).str
                    val body = loop.body?.let { emitStatement(it, translator) } ?: ""
                    "for ($init; $cond;) {\n    $body\n}"
                }
            } else {
                inner.joinToString("\n") { emitStatement(it, translator) }
            }
        }

        is IrBlockBody -> statement.statements.joinToString("\n") { emitStatement(it, translator) }

        is IrSetValue -> {
            val value = emitExpr(statement.value, translator).str
            validator.withCurrentFunction { translator.assign(statement.symbol.owner.name.asString(), value) }
        }

        is IrSetField -> {
            val fqn     = "${statement.symbol.owner.parentClassOrNull?.fqNameWhenAvailable}.${statement.symbol.owner.name.asString()}"
            val builtin = Builtin.fromFqn(fqn)
            val value   = emitExpr(statement.value, translator).str

            if (builtin != null) {
                val builtinName = validator.withCurrentScope { translator.builtin(builtin) }
                return validator.withCurrentFunction { translator.assign(builtinName, value) }
            }

            val recv = statement.receiver?.let { "${emitExpr(it, translator).str}." } ?: ""
            val target = "$recv${statement.symbol.owner.name.asString()}"
            return validator.withCurrentFunction { translator.assign(target, value) }
        }

        is IrExpression -> {
            val e = emitExpr(statement, translator)
            if (e.type == Type.Void) e.str else "${e.str};"
        }

        else -> validator.printUnsupportedStatement(statement::class.simpleName) ?: ""
    }

    // ── if/else ───────────────────────────────────────────────────────────────

    private fun emitWhen(expr: IrWhen, translator: Translator): String = buildString {
        expr.branches.forEachIndexed { i, branch ->
            val body = emitStatement(branch.result, translator)
            when {
                branch.condition.isTrueConst() -> {
                    appendLine("else {")
                    appendLine("    $body")
                    append("}")
                }
                i == 0 -> {
                    val cond = emitExpr(branch.condition, translator).str
                    appendLine("if ($cond) {")
                    appendLine("    $body")
                    append("}")
                }
                else -> {
                    val cond = emitExpr(branch.condition, translator).str
                    appendLine(" else if ($cond) {")
                    appendLine("    $body")
                    append("}")
                }
            }
        }
    }

    // ── switch ────────────────────────────────────────────────────────────────

    private fun SwitchScope.emitSwitch(expr: IrWhen, translator: Translator): String {
        val subject = expr.origin?.let { emitExpr(expr, translator).str }
            ?: return validator.printSwitchWithoutSubject()

        val cases = expr.branches.joinToString("\n") { branch ->
            val body = emitStatement(branch.result, translator)
            if (branch.condition.isTrueConst()) translator.default(body)
            else translator.case(emitExpr(branch.condition, translator).str, body)
        }

        return validator.withCurrentFunction { translator.switch(subject, cases) }
    }

    // ── Expression emission ───────────────────────────────────────────────────

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun emitExpr(expr: IrExpression, translator: Translator): Expr = when (expr) {
        is IrConst -> Expr(emitConst(expr), expr.type.toType())

        is IrGetValue -> {
            val name = expr.symbol.owner.name.asString()

            // Handle <this> case, when implicit receiver calls getter
            if (name == "<this>") return Expr("", expr.type.toType())

            // Check if this value has an overridden type
            val overriddenType = inputParamTypes[expr.symbol]
            Expr(expr.symbol.owner.name.asString(), overriddenType ?: expr.type.toTypeOrNull() ?: Type.Void)
        }

        is IrGetField -> {
            val fqn = expr.symbol.owner.fqNameWhenAvailable?.asString() ?: ""

            // Walk to root declaring class to get canonical FQN
            val rootFqn = expr.symbol.owner.correspondingPropertySymbol
                ?.owner?.let { prop ->
                    var current = prop
                    while (current.overriddenSymbols.isNotEmpty()) {
                        current = current.overriddenSymbols.first().owner
                    }
                    current.parentClassOrNull?.fqNameWhenAvailable?.asString()
                        ?.let { "$it.${current.name.asString()}" }
                } ?: fqn

            val builtin = Builtin.fromFqn(rootFqn)
            if (builtin != null) {
                validateBuiltinAccess(builtin)
                return Expr(validator.withCurrentScope { translator.builtin(builtin) }, expr.type.toType())
            }

            val receiver = expr.receiver
            val fieldName = expr.symbol.owner.name.asString()
            if (receiver != null) {
                val recv = emitExpr(receiver, translator)
                val fieldAccess = validator.withCurrentScope { translator.fieldAccess(recv.str, fieldName, recv.type) }
                return Expr(fieldAccess, expr.type.toType())
            }

            return Expr(fieldName, expr.type.toType())
        }

        is IrConstructorCall -> {
            val type = expr.type.toType()
            val args = (0 until expr.valueArgumentsCount)
                .mapNotNull { expr.getValueArgument(it)?.let { a -> emitExpr(a, translator).str } }
                .joinToString(", ")
            Expr(validator.withCurrentFunction { translator.construct(type, args) }, type)
        }

        is IrCall -> emitCall(expr, translator)

        is IrTypeOperatorCall -> when (expr.operator) {
            IrTypeOperator.IMPLICIT_COERCION_TO_UNIT -> emitExpr(expr.argument, translator)
            IrTypeOperator.CAST,
            IrTypeOperator.IMPLICIT_CAST -> {
                val inner = emitExpr(expr.argument, translator)
                val type  = expr.typeOperand.toType()
                Expr(validator.withCurrentFunction { translator.construct(type, inner.str) }, type)
            }
            else -> emitExpr(expr.argument, translator)
        }

        is IrBlock -> {
            val last = expr.statements.lastOrNull()
            if (last is IrExpression) emitExpr(last, translator) else Expr("", Type.Void)
        }

        else -> {
            validator.printUnsupportedExpr(expr::class.simpleName)
            Expr("", Type.Void)
        }
    }

    @OptIn(DeprecatedForRemovalCompilerApi::class, UnsafeDuringIrConstructionAPI::class)
    private fun emitCall(expr: IrCall, translator: Translator): Expr {
        val fqName   = expr.symbol.owner.fqNameWhenAvailable?.asString() ?: ""
        val fnName   = expr.symbol.owner.name.asString()
        val receiver = expr.dispatchReceiver ?: expr.extensionReceiver
        val args     = (0 until expr.valueArgumentsCount)
            .mapNotNull { expr.getValueArgument(it)?.let { a -> emitExpr(a, translator) } }

        // type casting
        val castType = kotlinCastMap[fnName]
        if (castType != null && receiver != null) {
            val recv = emitExpr(receiver, translator)
            val result = validator.withCurrentFunction {
                translator.construct(castType, recv.str)
            }
            return Expr(result, castType)
        }

        // property setter
        if (fnName.startsWith("<set-")) {
            val propName = fnName.removePrefix("<set-").removeSuffix(">")
            val value    = args.firstOrNull()?.str ?: ""

            // Walk overridden symbols chain to find the root declaring class
            val rootProperty = expr.symbol.owner.correspondingPropertySymbol?.owner
                ?.let { prop ->
                    // Walk up overrides until we find the root
                    var current = prop
                    while (current.overriddenSymbols.isNotEmpty()) {
                        current = current.overriddenSymbols.first().owner
                    }
                    current
                }

            val declaringFqn = rootProperty
                ?.parentClassOrNull
                ?.fqNameWhenAvailable?.asString()
                ?: expr.symbol.owner.parentClassOrNull?.fqNameWhenAvailable?.asString()
                ?: ""

            val builtinFqn = "$declaringFqn.$propName"
            val builtin = Builtin.fromFqn(builtinFqn)
            if (builtin != null) {
                validateBuiltinAccess(builtin)
                val builtinName = validator.withCurrentScope { translator.builtin(builtin) }
                return Expr(
                    validator.withCurrentFunction { translator.assign(builtinName, value) },
                    Type.Void
                )
            }

            val receiver = expr.dispatchReceiver ?: expr.extensionReceiver
            val recv     = receiver?.let { emitExpr(it, translator) }
            val target   = if (recv == null || recv.str.isEmpty()) {
                propName
            } else {
                validator.withCurrentScope {
                    translator.fieldAccess(recv.str, propName, recv.type)
                }
            }

            return Expr(
                validator.withCurrentFunction { translator.assign(target, value) },
                Type.Void
            )
        }

        // property getter
        // IR can give a getter with brackets syntax, which needs to be replaced with just property name
        if (expr.origin == IrStatementOrigin.GET_PROPERTY) {
            val propName = fnName.removePrefix("<get-").removeSuffix(">")
            val recv     = receiver?.let { emitExpr(it, translator) }
            val propType = expr.type.toTypeOrNull() ?: Type.Void

            // Check if this is a builtin property access - walk overrides to root declaring class
            if (recv == null || recv.str.isEmpty()) {
                val rootFqn = expr.symbol.owner.correspondingPropertySymbol
                    ?.owner?.let { prop ->
                        var current = prop
                        while (current.overriddenSymbols.isNotEmpty()) {
                            current = current.overriddenSymbols.first().owner
                        }
                        current.parentClassOrNull?.fqNameWhenAvailable?.asString()
                            ?.let { "$it.${current.name.asString()}" }
                    } ?: expr.symbol.owner.parentClassOrNull
                    ?.fqNameWhenAvailable?.asString()
                    ?.let { "$it.$propName" }

                val builtin = rootFqn?.let { Builtin.fromFqn(it) }
                if (builtin != null) {
                    validateBuiltinAccess(builtin)
                    return Expr(
                        validator.withCurrentScope { translator.builtin(builtin) },
                        propType
                    )
                }
            }

            // Regular property access
            return if (recv == null || recv.str.isEmpty()) {
                Expr(propName, propType)
            } else {
                val access = validator.withCurrentScope {
                    translator.fieldAccess(recv.str, propName, recv.type)
                }
                Expr(access, propType)
            }
        }

        val returnType = expr.type.toType()

        // fragment shader functions
        if (fqName.endsWith(".discard")) {
            return Expr(validator.withScope<FragmentScope> { translator.discard() }, Type.Void)
        }

        // compute shader functions
        if (fqName.endsWith(".barrier")) {
            return Expr(validator.withScope<ComputeScope> { translator.barrier() }, Type.Void)
        }
        if (fqName.endsWith(".memoryBarrier")) {
            return Expr(validator.withScope<ComputeScope> { translator.memoryBarrier() }, Type.Void)
        }
        if (fqName.endsWith(".groupMemoryBarrier")) {
            return Expr(validator.withScope<ComputeScope> { translator.groupMemoryBarrier() }, Type.Void)
        }

        // swizzle operator
        if (receiver != null && fnName.isSwizzle()) {
            return Expr("${emitExpr(receiver, translator).str}.$fnName", returnType)
        }

        // binary operator
        val binOp = expr.origin?.toBinOpString()
        if (binOp != null && receiver != null) {
            val left  = emitExpr(receiver, translator).str
            val right = args.firstOrNull()?.str ?: ""
            return Expr(validator.withCurrentFunction { translator.op(left, binOp, right) }, returnType)
        }

        // bitwise operator
        val bitwiseOp = when (fnName) {
            "and"  -> "&"
            "or"   -> "|"
            "xor"  -> "^"
            "shl"  -> "<<"
            "shr"  -> ">>"
            "ushr" -> ">>"
            else   -> null
        }
        if (bitwiseOp != null && receiver != null) {
            val left  = emitExpr(receiver, translator).str
            val right = args.firstOrNull()?.str ?: ""
            return Expr(
                validator.withCurrentFunction { translator.op(left, bitwiseOp, right) },
                returnType
            )
        }
        if (fnName == "inv" && receiver != null) {
            return Expr("~${emitExpr(receiver, translator).str}", returnType)
        }

        // unary operator
        val unaryOp = expr.origin?.toUnaryOpString()
        if (unaryOp != null && receiver != null) {
            return Expr("$unaryOp${emitExpr(receiver, translator).str}", returnType)
        }
        // in case if origin is null, still check unary ops
        if (fnName == "unaryMinus" && receiver != null) {
            return Expr("-${emitExpr(receiver, translator).str}", returnType)
        }
        if (fnName == "unaryPlus" && receiver != null) {
            return Expr("+${emitExpr(receiver, translator).str}", returnType)
        }

        // array element operator
        if (expr.origin == IrStatementOrigin.GET_ARRAY_ELEMENT && receiver != null) {
            return Expr("${emitExpr(receiver, translator).str}[${args.firstOrNull()?.str ?: "0"}]", returnType)
        }

        // math functions
        if (fqName.startsWith("kotlin.math.")) {
            validator.requireInFunction(fnName)
            return Expr("${translator.math(fnName)}(${args.joinToString(", ") { it.str }})", returnType)
        }

        if (receiver != null) {
            val recv = emitExpr(receiver, translator)
            val fn = validator.currentFunction

            if (fn != null) when (recv.type) {
                is Type.Sampler -> when (fnName) {
                    "sample" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.texture(recv.str, tex.str, uv.str) }, returnType)
                    }
                    "sampleBias" -> {
                        val tex  = args.getOrElse(0) { return Expr("", returnType) }
                        val uv   = args.getOrElse(1) { return Expr("", returnType) }
                        val bias = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureBias(recv.str, tex.str, uv.str, bias.str) }, returnType)
                    }
                    "sampleLod" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        val lod = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureLod(recv.str, tex.str, uv.str, lod.str) }, returnType)
                    }
                    "sampleGrad" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        val dx  = args.getOrElse(2) { return Expr("", returnType) }
                        val dy  = args.getOrElse(3) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureGrad(recv.str, tex.str, uv.str, dx.str, dy.str) }, returnType)
                    }
                }

                is Type.SamplerShadow -> when (fnName) {
                    "sample" -> {
                        val tex  = args.getOrElse(0) { return Expr("", returnType) }
                        val uv   = args.getOrElse(1) { return Expr("", returnType) }
                        val refZ = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureShadow(recv.str, tex.str, uv.str, refZ.str) }, returnType)
                    }
                }

                else -> {}
            }
        }

        if (fqName.startsWith("com.cws.ksl.")) {
            validator.requireInFunction(fnName)
            val fn = validator.currentFunction!!
            return when (fnName) {
                "inverseSqrt" -> {
                    Expr(with(fn) { translator.inverseSqrt(args[0].str) }, returnType)
                }
                "inverse" -> {
                    Expr(with(fn) { translator.inverse(args[0].str) }, returnType)
                }
                "pow" -> {
                    val base = args[0]
                    val exp = args[1]
                    // If base is vector and exp is scalar, broadcast exp
                    val expStr = with(fn) {
                        translator.broadcastToMatch(exp.str, exp.type, base.type)
                    }
                    Expr("pow(${base.str}, $expStr)", returnType)
                }
                else -> {
                    // dot, cross, normalize, mix, etc. — same name across all targets
                    Expr("$fnName(${args.joinToString(", ") { it.str }})", returnType)
                }
            }
        }

        // ── User-defined function call ────────────────────────────────────────

        val parentIsShader = expr.symbol.owner.parentClassOrNull?.hasAnnotation(typeMapper.shader) == true
        val allArgs = if (parentIsShader) {
            args
        } else {
            buildList {
                receiver?.let { add(emitExpr(it, translator)) }
                addAll(args)
            }
        }

        return Expr("$fnName(${allArgs.joinToString(", ") { it.str }})", returnType)
    }

    // ── Builtin scope validation ──────────────────────────────────────────────

    private fun validateBuiltinAccess(builtin: Builtin) {
        when (builtin) {
            Builtin.Position,
            Builtin.VertexIndex,
            Builtin.InstanceIndex        -> validator.requireScopes<FunctionScope, VertexScope>(builtin.name)
            Builtin.FragCoord,
            Builtin.FrontFacing          -> validator.requireScopes<FunctionScope, FragmentScope>(builtin.name)
            Builtin.GlobalInvocationId,
            Builtin.LocalInvocationId,
            Builtin.WorkgroupId,
            Builtin.LocalInvocationIndex -> validator.requireScopes<FunctionScope, ComputeScope>(builtin.name)
        }
    }

    @OptIn(DeprecatedForRemovalCompilerApi::class, UnsafeDuringIrConstructionAPI::class)
    private fun emitIoStruct(
        declaration: IrClass,
        shaderStage: ShaderStage,
        mode: Type.Stage.Mode,
        translator: Translator
    ): String {
        val fields = declaration.declarations
            .filterIsInstance<IrProperty>()
            .mapIndexed { i, prop ->
                val location = prop.backingField.getAnnotationValue(typeMapper.location, Location::index.name, i)
                Type.Stage.Field(prop.name.asString(), typeMapper.map(prop.getter!!.returnType), location)
            }

        return validator.withCurrentShader {
            translator.stage(
                shaderStage.toShaderType(),
                Type.Stage(declaration.name.asString(), fields.toTypedArray(), mode),
            )
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrType.toTypeOrNull(): Type? {
        val owner = classOrNull?.owner
        if (owner?.hasAnnotation(typeMapper.shader) == true) return null
        return try {
            typeMapper.map(this)
        } catch (e: ShaderCompileException) {
            null
        }
    }

    private fun IrType.toType(): Type = toTypeOrNull() ?: Type.Void

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrClass.shaderStage(): ShaderStage? {
        val fqn = superTypes.firstOrNull()?.classOrNull?.owner?.fqNameWhenAvailable?.asString()
            ?: return null
        return ShaderStage.fromFqn(fqn)
    }

    private fun emitConst(expr: IrConst): String = when (val v = expr.value) {
        is Float  -> {
            val s = v.toString()
            if ('.' in s) s else "$s.0"
        }
        is Int     -> v.toString()
        is UInt    -> v.toInt().toString()
        is Double,
        is Long,
        is ULong   -> validator.printUnsupportedExpr(v.toString()).orEmpty()
        is Boolean -> v.toString()
        else       -> v.toString()
    }

    private fun IrStatementOrigin.toBinOpString(): String? = when (this) {
        // Math
        IrStatementOrigin.PLUS   -> "+";
        IrStatementOrigin.MINUS  -> "-"
        IrStatementOrigin.MUL    -> "*";
        IrStatementOrigin.DIV    -> "/"
        IrStatementOrigin.PERC   -> "%"
        // Logical
        IrStatementOrigin.EQEQ   -> "=="
        IrStatementOrigin.EXCLEQ -> "!="
        IrStatementOrigin.LT     -> "<"
        IrStatementOrigin.LTEQ   -> "<="
        IrStatementOrigin.GT     -> ">"
        IrStatementOrigin.GTEQ   -> ">="
        IrStatementOrigin.ANDAND -> "&&"
        IrStatementOrigin.OROR   -> "||"
        else -> null
    }

    private fun IrStatementOrigin.toUnaryOpString(): String? = when (this) {
        IrStatementOrigin.UMINUS -> "-"
        IrStatementOrigin.EXCL -> "!"
        else -> null
    }

    private fun String.isSwizzle() = length in 2..4 && all { it in "xyzwrgbastpq" }

    private fun ShaderStage.toShaderType() = when (this) {
        ShaderStage.Vertex -> ShaderType.Vertex
        ShaderStage.Fragment -> ShaderType.Fragment
        ShaderStage.Compute -> ShaderType.Compute
        ShaderStage.Helper -> ShaderType.Helper
    }

    private fun IrField.constantValue(translator: Translator): String? {
        return when (val expr = initializer?.expression) {
            is IrConst -> emitConst(expr)
            is IrConstructorCall -> emitExpr(expr, translator).str
            is IrCall -> emitExpr(expr, translator).str
            else -> null
        }
    }
}