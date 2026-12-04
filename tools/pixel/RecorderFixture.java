/* SPDX-License-Identifier: GPL-3.0-or-later */
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

/** Creates a deliberately incompatible DEX for patch rejection tests, never installation. */
public class RecorderFixture {
    private static final String APPLICATION =
        "Lcom/google/android/apps/recorder/ui/application/RecorderApplication;";

    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !(args[2].equals("opcode") || args[2].equals("reference"))) {
            throw new IllegalArgumentException("Usage: RecorderFixture original.apk new-directory opcode|reference");
        }
        Path output = Path.of(args[1]);
        Files.createDirectory(output);
        var container = DexFileFactory.loadDexContainer(new File(args[0]), Opcodes.getDefault());
        int matches = 0;
        for (String entry : container.getDexEntryNames()) {
            DexFile dex = container.getEntry(entry).getDexFile();
            boolean contains = dex.getClasses().stream().anyMatch(c -> c.getType().equals(APPLICATION));
            if (!contains) continue;
            var rewriter = new DexRewriter(new RewriterModule() {
                @Override public Rewriter<Method> getMethodRewriter(Rewriters rewriters) {
                    return method -> {
                        if (!method.getDefiningClass().equals(APPLICATION) ||
                            !method.getName().equals("onCreate") ||
                            !method.getParameterTypes().isEmpty() || !method.getReturnType().equals("V")) {
                            return method;
                        }
                        var body = new MutableMethodImplementation(method.getImplementation());
                        if (args[2].equals("opcode")) {
                            if (body.getInstructions().get(1).getOpcode() != Opcode.NOP) {
                                throw new IllegalStateException("Expected baseline NOP");
                            }
                            body.replaceInstruction(1, new BuilderInstruction12x(Opcode.MOVE, 0, 0));
                        } else {
                            int register = ((OneRegisterInstruction) body.getInstructions().get(13)).getRegisterA();
                            body.replaceInstruction(13, new BuilderInstruction21c(Opcode.CONST_STRING, register,
                                new ImmutableStringReference("Changed unsupported-device message for rejection test")));
                        }
                        return new ImmutableMethod(method.getDefiningClass(), method.getName(),
                            method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                            method.getAnnotations(), method.getHiddenApiRestrictions(), body);
                    };
                }
            });
            // APK DEX entries are flat names; reject unexpected paths before writing.
            if (!entry.matches("classes(?:[2-9][0-9]*)?\\.dex")) {
                throw new IllegalStateException("Unexpected DEX entry: " + entry);
            }
            DexPool.writeTo(output.resolve(entry).toString(), rewriter.getDexFileRewriter().rewrite(dex));
            matches++;
        }
        if (matches != 1) throw new IllegalStateException("Expected one Application DEX; got " + matches);
    }
}
