package com.cws.ksl.ir

import com.cws.ksl.ComputeShader
import com.cws.ksl.FragmentShader
import com.cws.ksl.KslLocation
import com.cws.ksl.VertexShader
import com.cws.ksl.core.KslConfigs
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.KslSourceLocation
import com.cws.ksl.core.KslAnalyzer
import com.cws.ksl.core.KslException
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
import com.cws.ksl.core.types.KslShaderType
import com.cws.ksl.core.types.KslType
import org.jetbrains.kotlin.DeprecatedForRemovalCompilerApi
import org.jetbrains.kotlin.backend.jvm.ir.constantValue
import org.jetbrains.kotlin.ir.IrElement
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

data class Expr(val value: String, val type: KslType)

class IrVisitor(
    private val configs: KslConfigs,
) : IrVisitorVoid() {

    val glslOutputs = mutableMapOf<String, String>()
    val spirvOutputs = mutableMapOf<String, ByteArray>()
    val wgslOutputs = mutableMapOf<String, String>()
    val mslOutputs  = mutableMapOf<String, String>()

    private val analyzer = KslAnalyzer(configs)
    private val typeMapper = IrTypeMapper(analyzer)
    private val spirvCompiler = SpirvCompiler()

    private val inputParamTypes = mutableMapOf<IrValueSymbol, KslType>()

    private var currentFile: IrFile? = null
        set(value) {
            field = value
            updateSourceLocation()
        }

    private var currentElement: IrElement? = null
        set(value) {
            field = value
            updateSourceLocation()
        }

    // emitted IR fields for shader
    private val constants = mutableListOf<IrField>()
    private val arrays = mutableListOf<IrField>()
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

    private val emittedClasses = mutableSetOf<String>()
    private val emittedShaderStructs = mutableSetOf<String>()

    private val translators = configs.languages.associateWith {
        when (it) {
            ShaderLanguage.GLSL -> GLSLTranslator()
            ShaderLanguage.WGSL -> WGSLTranslator()
            ShaderLanguage.MSL -> MSLTranslator()
        }
    }

    private val kotlinCastMap = mapOf(
        "toFloat"  to KslType.Float,
        "toInt"    to KslType.Int,
        "toUInt"   to KslType.UInt,
        "toDouble" to KslType.Float,
        "toLong"   to KslType.Int,
        "toULong"  to KslType.UInt,
    )

    override fun visitFile(declaration: IrFile) {
        currentFile = declaration
        super.visitFile(declaration)
    }

    override fun visitElement(element: IrElement) {
        currentElement = element
        element.acceptChildrenVoid(this)
    }

    private fun updateSourceLocation() {
        currentElement?.let { element ->
            currentFile?.let { file ->
                val path = file.path
                val fileEntry = file.fileEntry
                val file = fileEntry.name.substringAfterLast("/")
                val line = fileEntry.getLineNumber(element.startOffset) + 1
                val column = fileEntry.getColumnNumber(element.startOffset) + 1
                val sourceLocation = KslLogger.sourceLocation
                if (sourceLocation == null) {
                    KslLogger.sourceLocation = KslSourceLocation(
                        path = path,
                        file = file,
                        line = line,
                        column = column,
                    )
                } else {
                    sourceLocation.path = path
                    sourceLocation.file = file
                    sourceLocation.line = line
                    sourceLocation.column = column
                }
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

            val source = analyzer.withNewScope(shaderScope) {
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
                ShaderLanguage.MSL  -> mslOutputs[name] = source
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
                is KslType.Primitive, is KslType.Vector, is KslType.Matrix -> constants.add(field)
                is KslType.ArraySized, is KslType.ArrayUnsized -> arrays.add(field)
                else -> {}
            }
        }

        when (owner.defaultType.toType()) {
            is KslType.Sampler -> sampler.add(field)
            is KslType.SamplerShadow -> samplerShadow.add(field)
            is KslType.Texture1 -> texture1.add(field)
            is KslType.Texture2 -> texture2.add(field)
            is KslType.Texture3 -> texture3.add(field)
            is KslType.Texture2Array -> texture2Array.add(field)
            is KslType.TextureCube -> textureCube.add(field)
            is KslType.TextureCubeArray -> textureCubeArray.add(field)
            is KslType.TextureMultisample -> textureMultisample.add(field)
            else -> {}
        }
    }

    private fun clearResourceFields() {
        constants.clear()
        arrays.clear()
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
                currentElement = decl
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
            emitIoStruct(it, stage, KslType.Stage.Mode.Input, translator)
        }

        val output = (typeArgs?.getOrNull(1) as? IrSimpleType)
            ?.classOrNull?.owner?.takeIf {
                it.hasAnnotation(typeMapper.shaderInput) || it.hasAnnotation(typeMapper.shaderOutput)
            }

        val outputDecl = output?.let {
            emitIoStruct(it, stage, KslType.Stage.Mode.Output, translator)
        }

        return buildString {
            // Header
            appendLine(
                analyzer.withScope<ShaderScope> {
                    translator.header(stage.toShaderType(), declaration.name.asString())
                }
            )

            // I/O structs
            inputDecl?.let  { appendLine(it) }
            outputDecl?.let { appendLine(it) }

            // Struct declarations
            uniformBuffers.forEach { field ->
                println("KSL UBO typeMapper.map called with: property=${field.name} type=${field.type.render()}")
                val type = typeMapper.map(field)
                if (type is KslType.UniformBuffer) {
                    field.type.classOrNull?.owner?.declarations
                        ?.filterIsInstance<IrProperty>()
                        ?.filter { it.backingField != null }
                        ?.filter { !it.isFakeOverride }
                        ?.forEach { property ->
                            val backingField = property.backingField ?: return@forEach
                            println("KSL UBO struct scan: property=${property.name} type=${backingField.type.render()}")
                            val propertyType = typeMapper.map(backingField)
                            appendLine(emitStruct(propertyType, translator))
                        }
                }
            }
            storageBuffers.forEach { field ->
                println("KSL SSBO typeMapper.map called with: property=${field.name} type=${field.type.render()}")
                val type = typeMapper.map(field)
                if (type is KslType.StorageBuffer) {
                    field.type.classOrNull?.owner?.declarations
                        ?.filterIsInstance<IrProperty>()
                        ?.filter { it.backingField != null }
                        ?.filter { !it.isFakeOverride }
                        ?.forEach { property ->
                            val backingField = property.backingField ?: return@forEach
                            println("KSL SSBO struct scan: property=${property.name} type=${backingField.type.render()}")
                            val propertyType = typeMapper.map(backingField)
                            appendLine(emitStruct(propertyType, translator))
                        }
                }
            }

            // Uniform Buffer
            uniformBuffers.forEach { field ->
                appendLine(emitResource<KslType.UniformBuffer>(field.type.classOrNull!!.owner) {
                    translator.uniformBuffer(field.name.asString(), it)
                })
            }

            // Storage Buffer
            storageBuffers.forEach { field ->
                appendLine(emitResource<KslType.StorageBuffer>(field.type.classOrNull!!.owner) {
                    translator.storageBuffer(field.name.asString(), it)
                })
            }

            // Sampler
            sampler.forEach { field ->
                appendLine(emitResource<KslType.Sampler>(field) {
                    translator.samplerDeclare(field.name.asString(), it)
                })
            }

            // Sampler Shadow
            samplerShadow.forEach { field ->
                appendLine(emitResource<KslType.SamplerShadow>(field) {
                    translator.samplerDeclare(field.name.asString(), it)
                })
            }

            // Texture1
            texture1.forEach { field ->
                appendLine(emitResource<KslType.Texture1>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture2
            texture2.forEach { field ->
                appendLine(emitResource<KslType.Texture2>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture3
            texture3.forEach { field ->
                appendLine(emitResource<KslType.Texture3>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Texture2Array
            texture2Array.forEach { field ->
                appendLine(emitResource<KslType.Texture2Array>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureCube
            textureCube.forEach { field ->
                appendLine(emitResource<KslType.TextureCube>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureCubeArray
            textureCubeArray.forEach { field ->
                appendLine(emitResource<KslType.TextureCubeArray>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // TextureMultisample
            textureMultisample.forEach { field ->
                appendLine(emitResource<KslType.TextureMultisample>(field) {
                    translator.textureDeclare(field.name.asString(), it)
                })
            }

            // Constants
            constants.forEach { field ->
                field.constantValue(translator)?.let { constValue ->
                    appendLine(
                        analyzer.withCurrentShader {
                            translator.const(field.type.toType(), field.name.asString(), constValue)
                        }
                    )
                }
            }

            // Arrays
            arrays.forEach { field ->
                currentElement = field
                appendLine(
                    analyzer.withCurrentShader {
                        translator.declare(typeMapper.map(field), field.name.asString())
                    }
                )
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
    private fun emitStruct(
        type: KslType,
        translator: Translator,
    ): String = buildString {
        when (type) {
            is KslType.Struct -> {
                // First emit any nested structs this struct depends on
                type.fields.forEach { (_, fieldType) ->
                    append(emitStruct(fieldType, translator))
                }
                // Then emit this struct itself
                val fqn = type.name
                if (emittedShaderStructs.add(fqn)) {
                    appendLine(
                        analyzer.withScope<ShaderScope> {
                            translator.struct(type)
                        }
                    )
                }
            }
            is KslType.ArraySized -> append(emitStruct(type.element, translator))
            is KslType.ArrayUnsized -> append(emitStruct(type.element, translator))
            else -> {}
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private inline fun <reified T : KslType> emitResource(
        declaration: IrClass,
        block: ShaderScope.(T) -> String,
    ): String {
        return analyzer.withCurrentShader {
            currentElement = declaration
            val type = typeMapper.map(declaration.defaultType)
            if (type is T) block(type) else ""
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private inline fun <reified T : KslType> emitResource(
        field: IrField,
        block: ShaderScope.(T) -> String,
    ): String {
        return analyzer.withCurrentShader {
            currentElement = field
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
                    KslType.Stage(inputClass.name.asString(), emptyArray(), KslType.Stage.Mode.Input)
            }
        }

        val body = analyzer.withNewScope(FunctionScope()) {
            fn.body!!.statements.joinToString("\n") { "    " + emitStatement(it, translator) }
        }

        return when (stage) {
            ShaderStage.Vertex -> analyzer.withScope<VertexScope> {
                translator.vertexMain(input?.name?.asString(), output?.name?.asString(), body)
            }
            ShaderStage.Fragment -> analyzer.withScope<FragmentScope> {
                translator.fragmentMain(input?.name?.asString(), output?.name?.asString(), body)
            }
            ShaderStage.Compute -> analyzer.withScope<ComputeScope> {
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
            analyzer.withCurrentShader {
                translator.param(p.type.toType(), p.name.asString())
            }
        }

        val body = analyzer.withNewScope(FunctionScope()) {
            fn.body!!.statements.joinToString("\n") { "    " + emitStatement(it, translator) }
        }

        return analyzer.withCurrentShader {
            translator.function(returnType, fn.name.asString(), params, body)
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun emitStatement(statement: IrStatement, translator: Translator): String {
        currentElement = statement
        return when (statement) {
            is IrVariable -> {
                val type = statement.type.toType()
                val init = statement.initializer?.let { emitExpr(it, translator).value }
                analyzer.withCurrentFunction {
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
                            .map { value.getValueArgument(it)?.let { a -> emitExpr(a, translator).value } ?: "" }
                        return analyzer.withCurrentFunction {
                            translator.returnOutput(returnClass.name.asString(), args, fieldNames)
                        }
                    }
                }

                if (value.type.isUnit()) {
                    analyzer.withCurrentFunction { translator.returnVoid() }
                } else {
                    analyzer.withCurrentFunction { translator.returnValue(emitExpr(value, translator).value) }
                }
            }

            is IrWhen -> if (statement.origin != null) {
                analyzer.withNewScope(SwitchScope()) { emitSwitch(statement, translator) }
            } else {
                analyzer.withNewScope(StatementScope()) { emitWhen(statement, translator) }
            }

            is IrWhileLoop -> analyzer.withNewScope(LoopScope()) {
                val cond = emitExpr(statement.condition, translator).value
                val body = statement.body?.let { "    " + emitStatement(it, translator) } ?: ""
                "while ($cond) {\n$body\n}"
            }

            is IrBreak -> {
                analyzer.requireScope<LoopScope>("break")
                "break;"
            }

            is IrContinue -> {
                analyzer.requireScope<LoopScope>("continue")
                "continue;"
            }

            is IrBlock -> {
                val inner = statement.statements
                // Kotlin for(i in range) desugars to [IrVariable iterator, IrWhileLoop]
                if (inner.size == 2 && inner[1] is IrWhileLoop) {
                    val init = emitStatement(inner[0], translator).trimEnd(';', ' ', '\n')
                    val loop = inner[1] as IrWhileLoop
                    analyzer.withNewScope(LoopScope()) {
                        val cond = emitExpr(loop.condition, translator).value
                        val body = loop.body?.let { emitStatement(it, translator) } ?: ""
                        "for ($init; $cond;) {\n    $body\n}"
                    }
                } else {
                    inner.joinToString("\n") { emitStatement(it, translator) }
                }
            }

            is IrBlockBody -> statement.statements.joinToString("\n") { emitStatement(it, translator) }

            is IrSetValue -> {
                val value = emitExpr(statement.value, translator).value
                analyzer.withCurrentFunction { translator.assign(statement.symbol.owner.name.asString(), value) }
            }

            is IrSetField -> {
                val fqn     = "${statement.symbol.owner.parentClassOrNull?.fqNameWhenAvailable}.${statement.symbol.owner.name.asString()}"
                val builtin = Builtin.fromFqn(fqn)
                val value   = emitExpr(statement.value, translator).value

                if (builtin != null) {
                    val builtinName = analyzer.withCurrentScope { translator.builtin(builtin) }
                    return analyzer.withCurrentFunction { translator.assign(builtinName, value) }
                }

                val recv = statement.receiver?.let { "${emitExpr(it, translator).value}." } ?: ""
                val target = "$recv${statement.symbol.owner.name.asString()}"
                return analyzer.withCurrentFunction { translator.assign(target, value) }
            }

            is IrExpression -> {
                val e = emitExpr(statement, translator)
                if (e.type == KslType.Void) e.value else "${e.value};"
            }

            else -> analyzer.printUnsupportedStatement(statement::class.simpleName) ?: ""
        }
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
                    val cond = emitExpr(branch.condition, translator).value
                    appendLine("if ($cond) {")
                    appendLine("    $body")
                    append("}")
                }
                else -> {
                    val cond = emitExpr(branch.condition, translator).value
                    appendLine(" else if ($cond) {")
                    appendLine("    $body")
                    append("}")
                }
            }
        }
    }

    // ── switch ────────────────────────────────────────────────────────────────

    private fun SwitchScope.emitSwitch(expr: IrWhen, translator: Translator): String {
        val subject = expr.origin?.let { emitExpr(expr, translator).value }
            ?: return analyzer.printSwitchWithoutSubject()

        val cases = expr.branches.joinToString("\n") { branch ->
            val body = emitStatement(branch.result, translator)
            if (branch.condition.isTrueConst()) translator.default(body)
            else translator.case(emitExpr(branch.condition, translator).value, body)
        }

        return analyzer.withCurrentFunction { translator.switch(subject, cases) }
    }

    // ── Expression emission ───────────────────────────────────────────────────

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun emitExpr(expr: IrExpression, translator: Translator): Expr {
        currentElement = expr
        return when (expr) {
            is IrConst -> Expr(emitConst(expr), expr.type.toType())

            is IrGetValue -> {
                val name = expr.symbol.owner.name.asString()

                // Handle <this> case, when implicit receiver calls getter
                if (name == "<this>") return Expr("", expr.type.toType())

                // Check if this value has an overridden type
                val overriddenType = inputParamTypes[expr.symbol]
                Expr(expr.symbol.owner.name.asString(), overriddenType ?: expr.type.toTypeOrNull() ?: KslType.Void)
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
                    return Expr(analyzer.withCurrentScope { translator.builtin(builtin) }, expr.type.toType())
                }

                val receiver = expr.receiver
                val fieldName = expr.symbol.owner.name.asString()
                if (receiver != null) {
                    val recv = emitExpr(receiver, translator)
                    val fieldAccess = analyzer.withCurrentScope { translator.fieldAccess(recv.value, fieldName, recv.type) }
                    return Expr(fieldAccess, expr.type.toType())
                }

                Expr(fieldName, expr.type.toType())
            }

            is IrConstructorCall -> {
                val type = expr.type.toType()
                val args = (0 until expr.valueArgumentsCount)
                    .mapNotNull { expr.getValueArgument(it)?.let { a -> emitExpr(a, translator).value } }
                    .joinToString(", ")
                Expr(analyzer.withCurrentFunction { translator.construct(type, args) }, type)
            }

            is IrCall -> emitCall(expr, translator)

            is IrTypeOperatorCall -> when (expr.operator) {
                IrTypeOperator.IMPLICIT_COERCION_TO_UNIT -> emitExpr(expr.argument, translator)
                IrTypeOperator.CAST,
                IrTypeOperator.IMPLICIT_CAST -> {
                    val inner = emitExpr(expr.argument, translator)
                    val type  = expr.typeOperand.toType()
                    Expr(analyzer.withCurrentFunction { translator.construct(type, inner.value) }, type)
                }
                else -> emitExpr(expr.argument, translator)
            }

            is IrBlock -> {
                val last = expr.statements.lastOrNull()
                if (last is IrExpression) emitExpr(last, translator) else Expr("", KslType.Void)
            }

            else -> {
                analyzer.printUnsupportedExpr(expr::class.simpleName)
                Expr("", KslType.Void)
            }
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
            val result = analyzer.withCurrentFunction {
                translator.construct(castType, recv.value)
            }
            return Expr(result, castType)
        }

        // property setter
        if (fnName.startsWith("<set-")) {
            val propName = fnName.removePrefix("<set-").removeSuffix(">")
            val value    = args.firstOrNull()?.value ?: ""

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
                val builtinName = analyzer.withCurrentScope { translator.builtin(builtin) }
                return Expr(
                    analyzer.withCurrentFunction { translator.assign(builtinName, value) },
                    KslType.Void
                )
            }

            val receiver = expr.dispatchReceiver ?: expr.extensionReceiver
            val recv     = receiver?.let { emitExpr(it, translator) }
            val target   = if (recv == null || recv.value.isEmpty()) {
                propName
            } else {
                analyzer.withCurrentScope {
                    translator.fieldAccess(recv.value, propName, recv.type)
                }
            }

            return Expr(
                analyzer.withCurrentFunction { translator.assign(target, value) },
                KslType.Void
            )
        }

        // property getter
        // IR can give a getter with brackets syntax, which needs to be replaced with just property name
        if (expr.origin == IrStatementOrigin.GET_PROPERTY) {
            val propName = fnName.removePrefix("<get-").removeSuffix(">")
            val recv     = receiver?.let { emitExpr(it, translator) }
            val propType = expr.type.toTypeOrNull() ?: KslType.Void

            // Check if this is a builtin property access - walk overrides to root declaring class
            if (recv == null || recv.value.isEmpty()) {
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
                        analyzer.withCurrentScope { translator.builtin(builtin) },
                        propType
                    )
                }
            }

            // Regular property access
            return if (recv == null || recv.value.isEmpty()) {
                Expr(propName, propType)
            } else {
                val access = analyzer.withCurrentScope {
                    translator.fieldAccess(recv.value, propName, recv.type)
                }
                Expr(access, propType)
            }
        }

        val returnType = expr.type.toType()

        // fragment shader functions
        if (fqName.endsWith(".discard")) {
            return Expr(analyzer.withScope<FragmentScope> { translator.discard() }, KslType.Void)
        }

        // compute shader functions
        if (fqName.endsWith(".barrier")) {
            return Expr(analyzer.withScope<ComputeScope> { translator.barrier() }, KslType.Void)
        }
        if (fqName.endsWith(".memoryBarrier")) {
            return Expr(analyzer.withScope<ComputeScope> { translator.memoryBarrier() }, KslType.Void)
        }
        if (fqName.endsWith(".groupMemoryBarrier")) {
            return Expr(analyzer.withScope<ComputeScope> { translator.groupMemoryBarrier() }, KslType.Void)
        }

        // swizzle operator
        if (receiver != null && fnName.isSwizzle()) {
            return Expr("${emitExpr(receiver, translator).value}.$fnName", returnType)
        }

        // binary operator
        val binOp = expr.origin?.toBinOpString()
        if (binOp != null && receiver != null) {
            val left  = emitExpr(receiver, translator).value
            val right = args.firstOrNull()?.value ?: ""
            return Expr(analyzer.withCurrentFunction { translator.op(left, binOp, right) }, returnType)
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
            val left  = emitExpr(receiver, translator).value
            val right = args.firstOrNull()?.value ?: ""
            return Expr(
                analyzer.withCurrentFunction { translator.op(left, bitwiseOp, right) },
                returnType
            )
        }
        if (fnName == "inv" && receiver != null) {
            return Expr("~${emitExpr(receiver, translator).value}", returnType)
        }

        // unary operator
        val unaryOp = expr.origin?.toUnaryOpString()
        if (unaryOp != null && receiver != null) {
            return Expr("$unaryOp${emitExpr(receiver, translator).value}", returnType)
        }
        // in case if origin is null, still check unary ops
        if (fnName == "unaryMinus" && receiver != null) {
            return Expr("-${emitExpr(receiver, translator).value}", returnType)
        }
        if (fnName == "unaryPlus" && receiver != null) {
            return Expr("+${emitExpr(receiver, translator).value}", returnType)
        }

        // array element operator
        if (expr.origin == IrStatementOrigin.GET_ARRAY_ELEMENT && receiver != null) {
            return Expr("${emitExpr(receiver, translator).value}[${args.firstOrNull()?.value ?: "0"}]", returnType)
        }

        // math functions
        if (fqName.startsWith("kotlin.math.")) {
            analyzer.requireInFunction(fnName)
            return Expr("${translator.math(fnName)}(${args.joinToString(", ") { it.value }})", returnType)
        }

        if (receiver != null) {
            val recv = emitExpr(receiver, translator)
            val fn = analyzer.currentFunction

            if (fn != null) when (recv.type) {
                is KslType.Sampler -> when (fnName) {
                    "sample" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.texture(recv.value, tex.value, uv.value) }, returnType)
                    }
                    "sampleBias" -> {
                        val tex  = args.getOrElse(0) { return Expr("", returnType) }
                        val uv   = args.getOrElse(1) { return Expr("", returnType) }
                        val bias = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureBias(recv.value, tex.value, uv.value, bias.value) }, returnType)
                    }
                    "sampleLod" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        val lod = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureLod(recv.value, tex.value, uv.value, lod.value) }, returnType)
                    }
                    "sampleGrad" -> {
                        val tex = args.getOrElse(0) { return Expr("", returnType) }
                        val uv  = args.getOrElse(1) { return Expr("", returnType) }
                        val dx  = args.getOrElse(2) { return Expr("", returnType) }
                        val dy  = args.getOrElse(3) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureGrad(recv.value, tex.value, uv.value, dx.value, dy.value) }, returnType)
                    }
                }

                is KslType.SamplerShadow -> when (fnName) {
                    "sample" -> {
                        val tex  = args.getOrElse(0) { return Expr("", returnType) }
                        val uv   = args.getOrElse(1) { return Expr("", returnType) }
                        val refZ = args.getOrElse(2) { return Expr("", returnType) }
                        return Expr(with(fn) { translator.textureShadow(recv.value, tex.value, uv.value, refZ.value) }, returnType)
                    }
                }

                else -> {}
            }
        }

        if (fqName.startsWith("com.cws.ksl.")) {
            analyzer.requireInFunction(fnName)
            val fn = analyzer.currentFunction!!
            return when (fnName) {
                "inverseSqrt" -> {
                    Expr(with(fn) { translator.inverseSqrt(args[0].value) }, returnType)
                }
                "inverse" -> {
                    Expr(with(fn) { translator.inverse(args[0].value) }, returnType)
                }
                "pow" -> {
                    val base = args[0]
                    val exp = args[1]
                    // If base is vector and exp is scalar, broadcast exp
                    val expStr = with(fn) {
                        translator.broadcastToMatch(exp.value, exp.type, base.type)
                    }
                    Expr("pow(${base.value}, $expStr)", returnType)
                }
                else -> {
                    // dot, cross, normalize, mix, etc. — same name across all targets
                    Expr("$fnName(${args.joinToString(", ") { it.value }})", returnType)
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

        return Expr("$fnName(${allArgs.joinToString(", ") { it.value }})", returnType)
    }

    // ── Builtin scope validation ──────────────────────────────────────────────

    private fun validateBuiltinAccess(builtin: Builtin) {
        when (builtin) {
            Builtin.Position,
            Builtin.VertexIndex,
            Builtin.InstanceIndex        -> analyzer.requireScopes<FunctionScope, VertexScope>(builtin.name)
            Builtin.FragCoord,
            Builtin.FrontFacing          -> analyzer.requireScopes<FunctionScope, FragmentScope>(builtin.name)
            Builtin.GlobalInvocationId,
            Builtin.LocalInvocationId,
            Builtin.WorkgroupId,
            Builtin.LocalInvocationIndex -> analyzer.requireScopes<FunctionScope, ComputeScope>(builtin.name)
        }
    }

    @OptIn(DeprecatedForRemovalCompilerApi::class, UnsafeDuringIrConstructionAPI::class)
    private fun emitIoStruct(
        declaration: IrClass,
        shaderStage: ShaderStage,
        mode: KslType.Stage.Mode,
        translator: Translator
    ): String {
        val fields = declaration.declarations
            .filterIsInstance<IrProperty>()
            .mapIndexed { i, prop ->
                currentElement = prop
                val location = prop.backingField.getAnnotationValue(typeMapper.location, KslLocation::index.name, i)
                KslType.Stage.Field(prop.name.asString(), typeMapper.map(prop.getter!!.returnType), location)
            }

        return analyzer.withCurrentShader {
            translator.stage(
                shaderStage.toShaderType(),
                KslType.Stage(declaration.name.asString(), fields.toTypedArray(), mode),
            )
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrType.toTypeOrNull(): KslType? {
        val owner = classOrNull?.owner
        if (owner?.hasAnnotation(typeMapper.shader) == true) return null
        return try {
            typeMapper.map(this)
        } catch (e: KslException) {
            null
        }
    }

    private fun IrType.toType(): KslType = toTypeOrNull() ?: KslType.Void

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
        is ULong   -> analyzer.printUnsupportedExpr(v.toString()).orEmpty()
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
        ShaderStage.Vertex -> KslShaderType.Vertex
        ShaderStage.Fragment -> KslShaderType.Fragment
        ShaderStage.Compute -> KslShaderType.Compute
        ShaderStage.Helper -> KslShaderType.Helper
    }

    private fun IrField.constantValue(translator: Translator): String? {
        return when (val expr = initializer?.expression) {
            is IrConst -> emitConst(expr)
            is IrConstructorCall -> emitExpr(expr, translator).value
            is IrCall -> emitExpr(expr, translator).value
            else -> null
        }
    }
}