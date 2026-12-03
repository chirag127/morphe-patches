/* SPDX-License-Identifier: GPL-3.0-or-later */
package app.chirag127.morphe.patches.targets.pixelrecorder

import app.morphe.patcher.PackageMetadata
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.w3c.dom.Element

private const val PACKAGE = "com.google.android.apps.recorder"
private const val VERSION = "1.1.289058594"
private const val VERSION_CODE = "11007013"
private const val APPLICATION = "Lcom/google/android/apps/recorder/ui/application/RecorderApplication;"
private const val PIXEL_FEATURE = "com.google.android.feature.PIXEL_2017_EXPERIENCE"

private fun requireRecorderTarget(metadata: PackageMetadata) {
    if (metadata.packageName != PACKAGE || metadata.versionName != VERSION ||
        metadata.versionCode != VERSION_CODE) {
        throw PatchException("Recorder requires $PACKAGE $VERSION ($VERSION_CODE); " +
            "received ${metadata.packageName} ${metadata.versionName} (${metadata.versionCode}).")
    }
}

private val recorderFeatureManifestPatch = resourcePatch {
    execute {
        requireRecorderTarget(packageMetadata)
        document("AndroidManifest.xml").use { manifest ->
            val features = manifest.getElementsByTagName("uses-feature")
            val pixel = (0 until features.length).map { features.item(it) as Element }
                .filter { it.getAttribute("android:name") == PIXEL_FEATURE }
            check(pixel.size == 1) { "Recorder Pixel feature declaration changed" }
            pixel.single().setAttribute("android:required", "false")
        }
    }
}

/**
 * The inspected legacy APK gates Application.onCreate on a Pixel feature.
 * Change only its feature literal to the microphone capability Recorder needs.
 * The lifecycle call, branch, initialization and other capability checks survive.
 */
@Suppress("unused")
val pixelRecorderUnlockPatch = bytecodePatch(
    name = "Pixel Recorder unlock (Poco F7)",
    description = "Legacy Recorder 1.1.289058594 only: replace its Pixel startup requirement with a microphone check. Device feature acceptance is experimental.",
    default = false,
) {
    compatibleWith(PACKAGE to setOf(VERSION))
    dependsOn(recorderFeatureManifestPatch)

    execute {
        requireRecorderTarget(packageMetadata)
        val app = classDefBy(APPLICATION)
        check(app.superclass == "Lfiw;") { "Recorder application superclass changed" }
        val method = app.methods.single {
            it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V"
        }
        val instructions = checkNotNull(method.implementation).instructions.toList()
        val prefix = listOf(
            Opcode.INVOKE_SUPER, Opcode.NOP, Opcode.INVOKE_STATIC, Opcode.MOVE_RESULT,
            Opcode.IF_NEZ, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT_OBJECT,
            Opcode.CONST_STRING, Opcode.INVOKE_VIRTUAL, Opcode.MOVE_RESULT,
            Opcode.IF_EQZ, Opcode.GOTO, Opcode.NEW_INSTANCE, Opcode.CONST_STRING,
            Opcode.INVOKE_DIRECT, Opcode.THROW,
        )
        check(instructions.take(prefix.size).map { it.opcode } == prefix) {
            "Recorder startup gate changed; refusing a broad replacement"
        }
        fun reference(index: Int) = (instructions[index] as? ReferenceInstruction)?.reference?.toString()
        check(reference(0) == "Lfiw;->onCreate()V" &&
            reference(2) == "Laxv;->e()Z" &&
            reference(5) == "$APPLICATION->getPackageManager()Landroid/content/pm/PackageManager;" &&
            reference(7) == PIXEL_FEATURE &&
            reference(8) == "Landroid/content/pm/PackageManager;->hasSystemFeature(Ljava/lang/String;)Z" &&
            reference(13) == "Cannot start Recorder on unsupported device") {
            "Recorder startup references changed"
        }
        check(instructions.count {
            ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == PIXEL_FEATURE
        } == 1) { "Recorder startup has ambiguous Pixel checks" }
        val register = (instructions[7] as OneRegisterInstruction).registerA
        val mutable = mutableClassDefBy(app).methods.single {
            it.name == method.name && it.parameterTypes == method.parameterTypes && it.returnType == method.returnType
        }
        mutable.replaceInstruction(7, BuilderInstruction21c(
            Opcode.CONST_STRING, register, ImmutableStringReference("android.hardware.microphone"),
        ))
    }
}
