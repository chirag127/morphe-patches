package app.matthew.chrome.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation

private const val CLEANUP = "Lapp/matthew/chrome/extension/DnsCleanup;"
private const val CLEANUP_BRIDGE = "Lapp/matthew/chrome/extension/CleanupBridge;"
private const val CONTENTS = "Lorg/chromium/content/browser/webcontents/WebContentsImpl;"
private const val PUBLIC_CONTENTS = "Lorg/chromium/content_public/browser/WebContents;"
private const val FRAME = "Lorg/chromium/content/browser/framehost/RenderFrameHostImpl;"
private const val PUBLIC_FRAME = "Lorg/chromium/content_public/browser/RenderFrameHost;"
private const val PROXY = "Lorg/chromium/content/browser/webcontents/WebContentsObserverProxy;"
private const val OBSERVER = "Lydu;"
private const val TAB = "Lorg/chromium/chrome/browser/tab/Tab;"
private const val GURL = "Lorg/chromium/url/GURL;"
private const val CALLBACK = "Lorg/chromium/content_public/browser/JavaScriptCallback;"

private fun Method.requireReferences(vararg references: String) {
    val actual = implementation!!.instructions.mapNotNull {
        (it as? ReferenceInstruction)?.reference?.toString()
    }.toSet()
    check(actual.containsAll(references.toList())) { "Cleanup hook changed: $this" }
}

/** Internal dependency: preserves the four public Chrome patches and exact target. */
val dnsCleanupPatch = bytecodePatch(
    description = "Runs the bundled DNS cosmetic cleanup in the primary frame's isolated world.",
    default = false,
) {
    compatibleWith(chromeCompatibility)
    dependsOn(modeTogglePatch)
    execute {
        requireTarget(packageMetadata)
        fun method(owner: String, name: String, parameters: List<String>, result: String): Method =
            classDefBy(owner).methods.single {
                it.name == name && it.parameterTypes == parameters && it.returnType == result
            }
        fun nativeMethod(owner: String, name: String, result: String, selector: Int, jni: String): Method {
            val target = method(owner, name, emptyList(), result)
            target.requireReferences(jni)
            check(target.implementation!!.instructions.any {
                it.opcode == Opcode.CONST_16 && (it as NarrowLiteralInstruction).narrowLiteral == selector
            }) { "Cleanup JNI selector changed: $target" }
            return target
        }
        // i() is used by primary-main-frame navigation observers and page context.
        // s2() is the distinct focused-frame accessor used by editing commands.
        val mainFrame = nativeMethod(CONTENTS, "i", PUBLIC_FRAME, 108, "LJ/N;->OJ(IJ)Ljava/lang/Object;")
        mainFrame.requireReferences("$CONTENTS->l()V", "$CONTENTS->T:J")
        val destroyed = nativeMethod(CONTENTS, "isDestroyed", "Z", 127, "LJ/N;->ZJ(IJ)Z")
        val privateContents = nativeMethod(CONTENTS, "isIncognito", "Z", 130, "LJ/N;->ZJ(IJ)Z")
        val committedUrl = nativeMethod(FRAME, "n", GURL, 97, "LJ/N;->OJ(IJ)Ljava/lang/Object;")
        val framePointer = method(FRAME, "getNativePointer", emptyList(), "J")
        framePointer.requireReferences("$FRAME->a:J")
        val privateFrame = method(FRAME, "isIncognito", emptyList(), "Z")
        privateFrame.requireReferences("$FRAME->c:Z")
        val spec = method(GURL, "l", emptyList(), "Ljava/lang/String;")
        spec.requireReferences("$GURL->a:Ljava/lang/String;", "$GURL->b:Z")
        val executor = method(FRAME, "l", listOf("Ljava/lang/String;", CALLBACK), "V")
        val code = executor.implementation!!.instructions.toList()
        check(executor.implementation!!.registerCount == 9 && code.map { it.opcode } == listOf(
            Opcode.IGET_WIDE, Opcode.CONST_16, Opcode.CONST_4, Opcode.MOVE_OBJECT,
            Opcode.MOVE_OBJECT, Opcode.INVOKE_STATIC_RANGE, Opcode.RETURN_VOID,
        )) { "Isolated-world executor changed" }
        check((code[1] as NarrowLiteralInstruction).narrowLiteral == 21 &&
            (code[2] as NarrowLiteralInstruction).narrowLiteral == 4) { "Expected isolated world 4" }
        executor.requireReferences("$FRAME->a:J", "LJ/N;->VIJOO(IIJLjava/lang/Object;Ljava/lang/Object;)V")
        val tabContents = method(TAB, "getWebContents", emptyList(), PUBLIC_CONTENTS)
        val tabDestroyed = method(TAB, "isDestroyed", emptyList(), "Z")
        check(classDefBy(PROXY).superclass == OBSERVER)
        check(classDefBy(OBSERVER).fields.single { it.name == "S" }.type == PUBLIC_CONTENTS)
        val getProxy = method(PROXY, "getFromWebContents", listOf(PUBLIC_CONTENTS), PROXY)
        getProxy.requireReferences(CONTENTS, "$CONTENTS->V:$PROXY")

        val bridgeClass = mutableClassDefBy(CLEANUP_BRIDGE)
        fun bridge(name: String, body: String) {
            val old = bridgeClass.methods.single { it.name == name }
            val replacement = MutableMethod(ImmutableMethod(old.definingClass, old.name, old.parameters,
                old.returnType, old.accessFlags, old.annotations, old.hiddenApiRestrictions,
                ImmutableMethodImplementation(8, emptyList(), emptyList(), emptyList())))
            replacement.addInstructions(0, body.trimIndent())
            bridgeClass.methods.remove(old)
            bridgeClass.methods.add(replacement)
        }
        val source = checkNotNull(object {}.javaClass.getResourceAsStream("/chrome/dns-ad-cleanup.user.js")) {
            "Bundled cleanup source missing"
        }.bufferedReader(Charsets.UTF_8).use { it.readText() }
        check(source.isNotBlank() && source.toByteArray(Charsets.UTF_8).size < 60000)
        val escaped = source.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t")
        bridge("source", """
            const-string v0, "$escaped"
            return-object v0
        """)
        bridge("isPatched", """
            const/4 v0, 0x1
            return v0
        """)
        bridge("contents", """
            check-cast p0, $TAB
            invoke-interface {p0}, $tabDestroyed
            move-result v0
            if-nez v0, :missing
            invoke-interface {p0}, $tabContents
            move-result-object v0
            return-object v0
            :missing
            const/4 v0, 0x0
            return-object v0
        """)
        bridge("observedContents", """
            check-cast p0, $OBSERVER
            iget-object v0, p0, $OBSERVER->S:$PUBLIC_CONTENTS
            return-object v0
        """)
        bridge("proxy", """
            check-cast p0, $PUBLIC_CONTENTS
            invoke-static {p0}, $getProxy
            move-result-object v0
            return-object v0
        """)
        // Treat destroyed contents as excluded before any native URL/settings access.
        bridge("isPrivate", """
            check-cast p0, $CONTENTS
            invoke-virtual {p0}, $destroyed
            move-result v0
            if-nez v0, :excluded
            invoke-virtual {p0}, $privateContents
            move-result v0
            return v0
            :excluded
            const/4 v0, 0x1
            return v0
        """)
        bridge("frame", """
            check-cast p0, $CONTENTS
            invoke-virtual {p0}, $destroyed
            move-result v0
            if-nez v0, :missing
            invoke-virtual {p0}, $mainFrame
            move-result-object v0
            return-object v0
            :missing
            const/4 v0, 0x0
            return-object v0
        """)
        bridge("url", """
            check-cast p0, $FRAME
            invoke-virtual {p0}, $privateFrame
            move-result v0
            if-nez v0, :missing
            invoke-virtual {p0}, $committedUrl
            move-result-object v0
            if-eqz v0, :missing
            invoke-virtual {v0}, $spec
            move-result-object v0
            return-object v0
            :missing
            const/4 v0, 0x0
            return-object v0
        """)
        bridge("execute", """
            check-cast p0, $FRAME
            invoke-virtual {p0}, $privateFrame
            move-result v0
            if-nez v0, :done
            invoke-virtual {p0}, $framePointer
            move-result-wide v0
            const-wide/16 v2, 0x0
            cmp-long v0, v0, v2
            if-eqz v0, :done
            const/4 v0, 0x0
            invoke-virtual {p0, p1, v0}, $executor
            :done
            return-void
        """)

        // The proxy's inherited S is uninitialized by R8. Associate it through
        // a real observer only AFTER c() completes registration. Replace returns
        // so branches to the original return also execute the association.
        val attach = mutableClassDefBy(OBSERVER).methods.single {
            it.name == "c" && it.parameterTypes == listOf(PUBLIC_CONTENTS) && it.returnType == "V"
        }
        check(attach.implementation!!.registerCount == 5)
        attach.requireReferences("$OBSERVER->S:$PUBLIC_CONTENTS", "$CONTENTS->V:$PROXY",
            "Lx7i;->a(Ljava/lang/Object;)Z")
        val returns = attach.implementation!!.instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_VOID }.toList()
        check(returns.size == 1)
        for ((index, _) in returns.reversed()) {
            attach.replaceInstruction(index, "invoke-static/range {p0 .. p0}, $CLEANUP->observe(Ljava/lang/Object;)V")
            attach.addInstructions(index + 1, "return-void")
        }
        val proxy = mutableClassDefBy(PROXY)
        for ((name, parameters) in listOf(
            "primaryMainDocumentElementAvailable" to emptyList(),
            "primaryPageChanged" to listOf("Lorg/chromium/content_public/browser/Page;"),
            "webContentsDestroyed" to emptyList(),
        )) {
            val hook = proxy.methods.single { it.name == name && it.parameterTypes == parameters && it.returnType == "V" }
            hook.requireReferences("$PROXY->T:Lx7i;", "$OBSERVER->$name(${parameters.joinToString("")})V")
            val callback = if (name == "webContentsDestroyed") "destroyed" else "document"
            hook.addInstructions(0, "invoke-static/range {p0 .. p0}, $CLEANUP->$callback(Ljava/lang/Object;)V")
        }
    }
}
