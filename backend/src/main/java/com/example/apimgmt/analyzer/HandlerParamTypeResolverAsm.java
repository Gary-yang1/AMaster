package com.example.apimgmt.analyzer;

import org.objectweb.asm.*;
import org.objectweb.asm.signature.SignatureReader;
import org.objectweb.asm.signature.SignatureVisitor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

public class HandlerParamTypeResolverAsm {

    public static final class MethodSig {
        public final String className;
        public final String methodName;
        public final String returnType;              // raw return type
        public final List<String> paramTypes;        // raw param types
        public final List<String> paramNames;
        public final String genericReturnType;       // best-effort generic return type
        public final List<String> genericParamTypes; // best-effort generic param types
        public final boolean isPublic;
        public final boolean isStatic;

        public MethodSig(String className, String methodName,
                         String returnType, List<String> paramTypes, List<String> paramNames,
                         String genericReturnType, List<String> genericParamTypes,
                         boolean isPublic, boolean isStatic) {
            this.className = className;
            this.methodName = methodName;
            this.returnType = returnType;
            this.paramTypes = paramTypes;
            this.paramNames = paramNames;
            this.genericReturnType = genericReturnType;
            this.genericParamTypes = genericParamTypes;
            this.isPublic = isPublic;
            this.isStatic = isStatic;
        }

        @Override
        public String toString() {
            String mods = (isPublic ? "public " : "") + (isStatic ? "static " : "");
            String genParams = String.join(", ", genericParamTypes.isEmpty() ? paramTypes : genericParamTypes);
            String genRet = (genericReturnType != null && !genericReturnType.isBlank()) ? genericReturnType : returnType;
            return mods + genRet + " " + className + "#" + methodName + "(" + genParams + ")";
        }
    }

    /**
     * 入口：jarsDir 是目录；handler 格式为 fully.qualified.Class#method
     * 支持：普通 jar (com/x/A.class) + boot jar (BOOT-INF/classes/com/x/A.class)
     */
    public static List<MethodSig> resolve(String jarsDir, String handler) throws IOException {
        Objects.requireNonNull(jarsDir, "jarsDir");
        Objects.requireNonNull(handler, "handler");

        String[] parts = parseHandler(handler);
        String className = parts[0];
        String methodName = parts[1];

        Path dir = Paths.get(jarsDir);
        if (!Files.isDirectory(dir)) {
            throw new IllegalArgumentException("jarsDir is not a directory: " + dir);
        }

        // 1) 找到 class 字节码（不需要依赖）
        LocatedClass lc = findClassBytesUnderDir(dir, className);
        if (lc == null) {
            // Try fallback: maybe it is inside a WEB-INF/classes structure (war) or lib
            // For now, let's just return empty list instead of throwing exception to avoid breaking the loop
            return Collections.emptyList();
            /*
            throw new IllegalStateException("Class not found in jarsDir: " + className
                    + "\nSearched entries:\n  - " + className.replace('.', '/') + ".class"
                    + "\n  - BOOT-INF/classes/" + className.replace('.', '/') + ".class");
             */
        }

        // 2) ASM 解析目标类，筛选指定 methodName
        List<MethodSig> out = new ArrayList<>();
        try {
            ClassReader cr = new ClassReader(lc.bytes);
            cr.accept(new ClassVisitor(Opcodes.ASM9) {
                String visitedClassName;
    
                @Override
                public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                    visitedClassName = name.replace('/', '.');
                }
    
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    // System.out.println("Visiting method: " + name + " expecting: " + methodName);
                    if (!name.equals(methodName)) return null;

                    // Skip synthetic or bridge methods
                    if ((access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) {
                        return null;
                    }

                    // raw types from descriptor
                    Type[] args = Type.getArgumentTypes(descriptor);
                    Type ret = Type.getReturnType(descriptor);
    
                    List<String> rawParams = new ArrayList<>(args.length);
                    for (Type a : args) rawParams.add(toJavaTypeName(a));
                    String rawRet = toJavaTypeName(ret);
    
                    boolean isPublic = (access & Opcodes.ACC_PUBLIC) != 0;
                    boolean isStatic = (access & Opcodes.ACC_STATIC) != 0;
    
                    // generic types from signature (best effort)
                    final String genRet;
                    final List<String> genParams;
                    if (signature != null && signature.contains("(")) {
                        GenericMethodSig g = parseGenericMethodSignature(signature);
                        if (g != null) {
                            genRet = g.returnType;
                            genParams = g.paramTypes;
                        } else {
                            genRet = null;
                            genParams = Collections.emptyList();
                        }
                    } else {
                        genRet = null;
                        genParams = Collections.emptyList();
                    }

                    // Calculate expected local variable indices for parameters
                    int[] paramIndices = new int[args.length];
                    int currentVarIndex = isStatic ? 0 : 1;
                    for (int i = 0; i < args.length; i++) {
                        paramIndices[i] = currentVarIndex;
                        currentVarIndex += args[i].getSize();
                    }

                    List<String> paramNames = new ArrayList<>(); // from visitParameter (MethodParameters)
                    String[] localVariableNames = new String[args.length]; // from visitLocalVariable (LocalVariableTable)

                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitParameter(String paramName, int paramAccess) {
                            paramNames.add(paramName);
                        }

                        @Override
                        public void visitLocalVariable(String name, String descriptor, String signature, Label start, Label end, int index) {
                            for (int i = 0; i < args.length; i++) {
                                if (paramIndices[i] == index) {
                                    // Only keep the first one encountered (or the one that looks like a param)
                                    // Usually parameters are defined early.
                                    if (localVariableNames[i] == null) {
                                        localVariableNames[i] = name;
                                    }
                                }
                            }
                        }

                        @Override
                        public void visitEnd() {
                            List<String> finalNames = new ArrayList<>(args.length);
                            
                            // Strategy:
                            // 1. If visitParameter populated paramNames, use it (it might be partial, but usually it's all or nothing).
                            // 2. If paramNames is empty or insufficient, fill from localVariableNames.
                            // 3. Fallback to "argN".
                            
                            // Note: visitParameter might be called for all parameters or none. 
                            // Sometimes it skips synthetic ones, but we are looking at source-level params mostly.
                            
                            boolean useMethodParameters = !paramNames.isEmpty();

                            for (int i = 0; i < args.length; i++) {
                                String n = null;
                                if (useMethodParameters && i < paramNames.size()) {
                                    n = paramNames.get(i);
                                }
                                
                                // Fallback to LocalVariableTable if null or blank
                                if ((n == null || n.isBlank()) && localVariableNames[i] != null) {
                                    n = localVariableNames[i];
                                }
                                
                                // Final fallback
                                if (n == null || n.isBlank()) {
                                    n = "arg" + i;
                                }
                                finalNames.add(n);
                            }

                            out.add(new MethodSig(
                                    visitedClassName != null ? visitedClassName : className,
                                    name,
                                    rawRet,
                                    rawParams,
                                    finalNames,
                                    genRet,
                                    genParams,
                                    isPublic,
                                    isStatic
                            ));
                        }
                    };
                }
            }, ClassReader.SKIP_FRAMES); // Removed SKIP_DEBUG to allow reading LocalVariableTable
        } catch (Exception e) {
             System.err.println("Error analyzing class bytes for " + className + ": " + e.getMessage());
             e.printStackTrace();
        }

        out.sort(Comparator.comparingInt((MethodSig a) -> a.paramTypes.size()).reversed());
        return out;
    }

    // =========================
    // class locate (jar root + BOOT-INF/classes)
    // =========================

    private static final class LocatedClass {
        final Path jarPath;
        final String entryName;
        final byte[] bytes;
        LocatedClass(Path jarPath, String entryName, byte[] bytes) {
            this.jarPath = jarPath;
            this.entryName = entryName;
            this.bytes = bytes;
        }
    }

    private static LocatedClass findClassBytesUnderDir(Path dir, String className) throws IOException {
        String rel = className.replace('.', '/') + ".class";
        String bootRel = "BOOT-INF/classes/" + rel;

        try (Stream<Path> s = Files.walk(dir)) {
            for (Path jar : s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".jar")).toList()) {
                LocatedClass hit = findClassInJar(jar, rel, bootRel);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static LocatedClass findClassInJar(Path jarPath, String rel, String bootRel) {
        try (JarFile jf = new JarFile(jarPath.toFile())) {
            JarEntry e1 = jf.getJarEntry(rel);
            if (e1 != null) {
                byte[] bytes = readAllBytes(jf.getInputStream(e1));
                return new LocatedClass(jarPath, rel, bytes);
            }
            JarEntry e2 = jf.getJarEntry(bootRel);
            if (e2 != null) {
                byte[] bytes = readAllBytes(jf.getInputStream(e2));
                return new LocatedClass(jarPath, bootRel, bytes);
            }
        } catch (Exception ignore) {}
        return null;
    }

    private static byte[] readAllBytes(InputStream is) throws IOException {
        try (is) {
            return is.readAllBytes();
        }
    }

    // =========================
    // handler parse
    // =========================

    private static String[] parseHandler(String handler) {
        int idx = handler.lastIndexOf('#');
        if (idx <= 0 || idx == handler.length() - 1) {
            throw new IllegalArgumentException("Bad handler format, expect: fully.qualified.Class#method, got: " + handler);
        }
        String cls = handler.substring(0, idx).trim();
        String m = handler.substring(idx + 1).trim();
        if (cls.isEmpty() || m.isEmpty()) {
            throw new IllegalArgumentException("Bad handler format: " + handler);
        }
        return new String[]{cls, m};
    }

    // =========================
    // type formatting (descriptor -> java name)
    // =========================

    private static String toJavaTypeName(Type t) {
        switch (t.getSort()) {
            case Type.VOID: return "void";
            case Type.BOOLEAN: return "boolean";
            case Type.CHAR: return "char";
            case Type.BYTE: return "byte";
            case Type.SHORT: return "short";
            case Type.INT: return "int";
            case Type.FLOAT: return "float";
            case Type.LONG: return "long";
            case Type.DOUBLE: return "double";
            case Type.ARRAY:
                return toJavaTypeName(t.getElementType()) + "[]".repeat(t.getDimensions());
            case Type.OBJECT:
                return t.getClassName(); // already dot
            case Type.METHOD:
            default:
                return t.getDescriptor();
        }
    }

    // =========================
    // generic signature parse (best effort)
    // =========================

    private static final class GenericMethodSig {
        final List<String> paramTypes = new ArrayList<>();
        String returnType;
    }

    /**
     * 解析 Method signature：比如 <T:Ljava/lang/Object;>(Ljava/util/List<TT;>;)TT;
     * 只还原参数、返回类型的泛型表达。
     */
    private static GenericMethodSig parseGenericMethodSignature(String signature) {
        try {
            GenericMethodSig gm = new GenericMethodSig();
            SignatureReader sr = new SignatureReader(signature);
            sr.accept(new SignatureVisitor(Opcodes.ASM9) {

                @Override
                public SignatureVisitor visitParameterType() {
                    TypeSigPrinter p = new TypeSigPrinter();
                    gm.paramTypes.add(p.out);
                    return p;
                }

                @Override
                public SignatureVisitor visitReturnType() {
                    TypeSigPrinter p = new TypeSigPrinter();
                    // returnType 最终在 p.visitEnd / visitBaseType 等写入 out
                    // 这里返回 p，并在解析完后 gm.returnType 赋值
                    return new SignatureVisitor(Opcodes.ASM9) {
                        TypeSigPrinter inner = p;

                        @Override public void visitBaseType(char descriptor) { inner.visitBaseType(descriptor); }
                        @Override public void visitTypeVariable(String name) { inner.visitTypeVariable(name); }
                        @Override public SignatureVisitor visitArrayType() { return inner.visitArrayType(); }
                        @Override public void visitClassType(String name) { inner.visitClassType(name); }
                        @Override public void visitInnerClassType(String name) { inner.visitInnerClassType(name); }
                        @Override public void visitTypeArgument() { inner.visitTypeArgument(); }
                        @Override public SignatureVisitor visitTypeArgument(char wildcard) { return inner.visitTypeArgument(wildcard); }
                        @Override public void visitEnd() {
                            inner.visitEnd();
                            gm.returnType = inner.out;
                        }
                    };
                }
            });
            // 有些 signature 解析回调里 returnType 未触发 visitEnd（例如 primitive），补一下
            if (gm.returnType == null) gm.returnType = "";
            return gm;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 将泛型 signature 片段打印成人类可读形式（简化实现，但足够做治理展示）。
     * 输出示例：java.util.List<java.lang.String>, T, ? extends Number, int[], Map<String, Integer>
     */
    private static final class TypeSigPrinter extends SignatureVisitor {
        String out = "";
        private final StringBuilder sb = new StringBuilder();
        private int arrayDepth = 0;
        private boolean startedClass = false;
        private boolean inTypeArgs = false;
        private boolean needComma = false;

        TypeSigPrinter() { super(Opcodes.ASM9); }

        @Override
        public void visitBaseType(char descriptor) {
            sb.append(primitiveName(descriptor));
            finish();
        }

        @Override
        public void visitTypeVariable(String name) {
            sb.append(name);
            finish();
        }

        @Override
        public SignatureVisitor visitArrayType() {
            arrayDepth++;
            return this;
        }

        @Override
        public void visitClassType(String name) {
            startedClass = true;
            sb.append(name.replace('/', '.'));
        }

        @Override
        public void visitInnerClassType(String name) {
            sb.append('.').append(name);
        }

        @Override
        public void visitTypeArgument() {
            // unbounded wildcard '?'
            beginTypeArgsIfNeeded();
            addCommaIfNeeded();
            sb.append('?');
            needComma = true;
        }

        @Override
        public SignatureVisitor visitTypeArgument(char wildcard) {
            beginTypeArgsIfNeeded();
            addCommaIfNeeded();

            if (wildcard == '+') sb.append("? extends ");
            else if (wildcard == '-') sb.append("? super ");
            // '=' means exact type, no prefix

            needComma = true;
            return this;
        }

        @Override
        public void visitEnd() {
            endTypeArgsIfNeeded();
            finish();
        }

        private void beginTypeArgsIfNeeded() {
            if (!inTypeArgs) {
                sb.append('<');
                inTypeArgs = true;
                needComma = false;
            }
        }

        private void endTypeArgsIfNeeded() {
            if (inTypeArgs) {
                sb.append('>');
                inTypeArgs = false;
            }
        }

        private void addCommaIfNeeded() {
            if (needComma) sb.append(", ");
        }

        private void finish() {
            if (arrayDepth > 0) {
                for (int i = 0; i < arrayDepth; i++) sb.append("[]");
                arrayDepth = 0;
            }
            out = sb.toString();
        }

        private static String primitiveName(char d) {
            return switch (d) {
                case 'V' -> "void";
                case 'Z' -> "boolean";
                case 'C' -> "char";
                case 'B' -> "byte";
                case 'S' -> "short";
                case 'I' -> "int";
                case 'F' -> "float";
                case 'J' -> "long";
                case 'D' -> "double";
                default -> String.valueOf(d);
            };
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println(resolve("/Users/gary/Desktop/安全开发/扫描器/trae/AMaster/backend/uploads/subsystems/12","com.ruoyi.web.controller.system.SysMenuController#list"));
    }

}
