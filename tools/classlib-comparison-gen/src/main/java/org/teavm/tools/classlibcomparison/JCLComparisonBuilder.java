/*
 *  Copyright 2014 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.tools.classlibcomparison;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.teavm.model.ReferenceCache;
import org.teavm.parsing.ClasspathClassHolderSource;
import org.teavm.parsing.ClasspathResourceProvider;
import org.teavm.parsing.resource.Resource;

public class JCLComparisonBuilder {
    private static final String TEMPLATE_PLACEHOLDER = "${CONTENT}";
    private ClassLoader classLoader = JCLComparisonBuilder.class.getClassLoader();
    private final Set<String> classNames = new HashSet<>();
    private String outputDirectory;

    public ClassLoader getClassLoader() {
        return classLoader;
    }

    public void setClassLoader(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    public String getOutputDirectory() {
        return outputDirectory;
    }

    public void setOutputDirectory(String outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.err.println("Usage: -output <directory>");
            System.exit(1);
        }
        JCLComparisonBuilder builder = new JCLComparisonBuilder();

        for (int i = 0; i < args.length; ++i) {
            if (args[i].equals("-output")) {
                builder.setOutputDirectory(args[++i]);
            }
        }

        builder.buildComparisonReport();
    }

    public void buildComparisonReport() throws IOException {
        List<JCLPackage> packages = buildModel();
        processModel(packages);
        new File(outputDirectory).mkdirs();
        copyResource("html/class_obj.png");
        copyResource("html/field_protected_obj.png");
        copyResource("html/field_public_obj.png");
        copyResource("html/jcl.css");
        copyResource("html/methpro_obj.png");
        copyResource("html/methpub_obj.png");
        copyResource("html/package_obj.png");
        copyResource("html/int_obj.png");
        copyResource("html/enum_obj.png");
        copyResource("html/annotation_obj.png");
        try (Writer out = new OutputStreamWriter(new FileOutputStream(new File(
                outputDirectory, "jcl.html")), StandardCharsets.UTF_8)) {
            generateHtml(out, packages);
        }
        File packagesDirectory = new File(outputDirectory, "packages");
        packagesDirectory.mkdirs();
        for (JCLPackage pkg : packages) {
            File file = new File(packagesDirectory, pkg.name + ".html");
            try (Writer out = Files.newBufferedWriter(file.toPath())) {
                generatePackageHtml(out, pkg);
            }
        }
        File classesDirectory = new File(outputDirectory, "classes");
        classesDirectory.mkdirs();
        for (JCLPackage pkg : packages) {
            for (JCLClass cls : pkg.classes) {
                File file = new File(classesDirectory, pkg.name + "." + cls.name + ".html");
                try (Writer out = Files.newBufferedWriter(file.toPath())) {
                    generateClassHtml(out, pkg, cls);
                }
            }
        }
    }

    private List<JCLPackage> buildModel() throws IOException {
        Map<String, JCLPackage> packageMap = new HashMap<>();
        // The host JDK supplies the reference API. Only MokaVM substitutions count as implementations.
        ClasspathResourceProvider library = new ClasspathResourceProvider(classLoader) {
            @Override
            public Iterator<Resource> getResources(String name) {
                return name.startsWith("java/") ? Collections.emptyIterator() : super.getResources(name);
            }
        };
        ClasspathClassHolderSource source = new ClasspathClassHolderSource(
                library, new ReferenceCache(), classLoader);
        JCLComparisonVisitor visitor = new JCLComparisonVisitor(source, packageMap);
        Path modules = FileSystems.getFileSystem(URI.create("jrt:/")).getPath("/modules");
        for (ModuleReference module : ModuleFinder.ofSystem().findAll()) {
            Path root = modules.resolve(module.descriptor().name());
            for (ModuleDescriptor.Exports export : module.descriptor().exports()) {
                if (export.isQualified() || !export.source().startsWith("java.")) {
                    continue;
                }
                Path directory = root.resolve(export.source().replace('.', '/'));
                try (DirectoryStream<Path> classes = Files.newDirectoryStream(directory, "*.class")) {
                    for (Path file : classes) {
                        try (InputStream input = Files.newInputStream(file)) {
                            new ClassReader(input).accept(visitor, ClassReader.SKIP_CODE
                                    | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                        }
                    }
                }
            }
        }

        for (JCLPackage pkg : packageMap.values()) {
            for (JCLClass cls : pkg.classes.toArray(new JCLClass[0])) {
                if (cls.outer != null) {
                    removeInnerPrivateClasses(packageMap, pkg, cls.name);
                }
            }
        }

        packageMap.values().removeIf((JCLPackage pkg) -> pkg.classes.isEmpty());
        for (JCLPackage pkg : packageMap.values()) {
            if (pkg.classes.stream().allMatch((JCLClass cls) -> cls.status == JCLStatus.MISSING)) {
                pkg.status = JCLStatus.MISSING;
            } else if (pkg.classes.stream().anyMatch((JCLClass cls) -> cls.status != JCLStatus.FOUND)) {
                pkg.status = JCLStatus.PARTIAL;
            }
        }

        return new ArrayList<>(packageMap.values());
    }

    private boolean removeInnerPrivateClasses(Map<String, JCLPackage> packageMap, JCLPackage pkg,
            String className) {
        JCLClass cls = pkg.classes.stream().filter((JCLClass c) -> c.name.equals(className))
                .findFirst().orElse(null);
        if (cls == null) {
            return true;
        }

        if (cls.outer != null) {
            int dot = cls.outer.lastIndexOf('.');
            String packageName = cls.outer.substring(0, dot);
            JCLPackage outerPackage = packageMap.get(packageName);
            String outerName = cls.outer.substring(dot + 1);
            if (outerPackage == null || removeInnerPrivateClasses(packageMap, outerPackage, outerName)) {
                pkg.classes.remove(cls);
                return true;
            }
        }

        return false;
    }

    private void processModel(List<JCLPackage> packages) {
        classNames.clear();
        packages.sort(Comparator.comparing((JCLPackage pkg) -> pkg.name));
        for (JCLPackage pkg : packages) {
            pkg.classes.sort(Comparator.comparing((JCLClass cls) -> cls.name));
            for (JCLClass cls : pkg.classes) {
                classNames.add(pkg.name + "." + cls.name);
            }
        }
    }

    private void copyResource(String name) throws IOException {
        String simpleName = name.substring(name.lastIndexOf('/') + 1);
        try (InputStream input = classLoader.getResourceAsStream(name);
                FileOutputStream output = new FileOutputStream(new File(outputDirectory, simpleName))) {
            input.transferTo(output);
        }
    }

    private void generateHtml(Writer out, List<JCLPackage> packages) throws IOException {
        int complete = 0;
        int partial = 0;
        for (JCLPackage pkg : packages) {
            for (JCLClass cls : pkg.classes) {
                if (cls.status == JCLStatus.FOUND) {
                    complete++;
                } else if (cls.status == JCLStatus.PARTIAL) {
                    partial++;
                }
            }
        }
        String template = readResourceString("html/jcl.html")
                .replace("${JDK}", Integer.toString(Runtime.version().feature()))
                .replace("${TOTAL}", Integer.toString(classNames.size()))
                .replace("${COMPLETE}", Integer.toString(complete))
                .replace("${PARTIAL}", Integer.toString(partial))
                .replace("${MISSING}", Integer.toString(classNames.size() - complete - partial));
        int placeholder = template.indexOf(TEMPLATE_PLACEHOLDER);
        out.write(template.substring(0, placeholder));
        for (JCLPackage pkg : packages) {
            writePackageRow(out, pkg, "packages/" + pkg.name + ".html");
        }
        out.write("</tbody>\n<tbody id=\"classes\" hidden>\n");
        for (JCLPackage pkg : packages) {
            for (JCLClass cls : pkg.classes) {
                writeClassRow(out, pkg, cls, true);
            }
        }
        out.write(template.substring(placeholder + TEMPLATE_PLACEHOLDER.length()));
    }

    private void writePackageRow(Writer out, JCLPackage pkg, String link) throws IOException {
        int present = 0;
        int complete = 0;
        for (JCLClass cls : pkg.classes) {
            if (cls.status != JCLStatus.MISSING) {
                present++;
            }
            if (cls.status == JCLStatus.FOUND) {
                complete++;
            }
        }
        String coverage = present + "/" + pkg.classes.size() + " classes · " + complete + " complete";
        writeRow(out, "package", link, pkg.status, escape(pkg.name), coverage);
    }

    private void generatePackageHtml(Writer out, JCLPackage pkg) throws IOException {
        String template = readResourceString("html/jcl-class.html").replace("${CLASSNAME}", pkg.name);
        int placeholder = template.indexOf(TEMPLATE_PLACEHOLDER);
        out.write(template.substring(0, placeholder));
        writePackageRow(out, pkg, null);
        for (JCLClass cls : pkg.classes) {
            writeClassRow(out, pkg, cls, false);
        }
        out.write(template.substring(placeholder + TEMPLATE_PLACEHOLDER.length()));
    }

    private void generateClassHtml(Writer out, JCLPackage pkg, JCLClass cls) throws IOException {
        String template = readResourceString("html/jcl-class.html");
        template = template.replace("${CLASSNAME}", pkg.name + "." + cls.name);
        int placeholderIndex = template.indexOf(TEMPLATE_PLACEHOLDER);
        String header = template.substring(0, placeholderIndex);
        String footer = template.substring(placeholderIndex + TEMPLATE_PLACEHOLDER.length());
        out.write(header);
        writePackageRow(out, pkg, "../packages/" + pkg.name + ".html");
        writeClassRow(out, pkg, cls, false);
        for (JCLItem item : cls.items) {
            String type;
            String name = item.name;
            switch (item.type) {
                case FIELD: {
                    type = "field";
                    int index = name.indexOf(':');
                    String desc = name.substring(index + 1);
                    name = name.substring(0, index) + " : " + printType(Type.getType(desc));
                    break;
                }
                case METHOD: {
                    type = "method";
                    int index = name.indexOf('(');
                    String desc = name.substring(index);
                    Type[] args = Type.getArgumentTypes(desc);
                    Type result = Type.getReturnType(desc);
                    StringBuilder sb = new StringBuilder();
                    name = name.substring(0, index);
                    if (name.equals("<init>")) {
                        name = cls.name;
                    }
                    sb.append(name).append("(");
                    for (int i = 0; i < args.length; ++i) {
                        if (i > 0) {
                            sb.append(", ");
                        }
                        sb.append(printType(args[i]));
                    }
                    sb.append(") : ").append(printType(result));
                    name = sb.toString();
                    break;
                }
                default:
                    type = "";
                    break;
            }
            if (item.visibility == JCLVisibility.PROTECTED) {
                type = "protected " + type;
            }
            writeRow(out, type, null, item.status, name, null);
        }
        out.write(footer);
    }

    private String readResourceString(String name) throws IOException {
        try (InputStream input = classLoader.getResourceAsStream(name)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private String printType(Type type) {
        switch (type.getSort()) {
            case Type.VOID:
                return "void";
            case Type.BOOLEAN:
                return "boolean";
            case Type.BYTE:
                return "byte";
            case Type.SHORT:
                return "short";
            case Type.INT:
                return "int";
            case Type.LONG:
                return "long";
            case Type.FLOAT:
                return "float";
            case Type.DOUBLE:
                return "double";
            case Type.CHAR:
                return "char";
            case Type.ARRAY: {
                StringBuilder sb = new StringBuilder(printType(type.getElementType()));
                for (int i = 0; i < type.getDimensions(); ++i) {
                    sb.append("[]");
                }
                return sb.toString();
            }
            case Type.OBJECT: {
                String simpleName = type.getClassName();
                simpleName = simpleName.substring(simpleName.lastIndexOf('.') + 1);
                if (!classNames.contains(type.getClassName())) {
                    return escape(simpleName);
                }
                return "<a href=\"" + type.getClassName() + ".html\">" + simpleName + "</a>";
            }
            default:
                return "";
        }
    }

    private void writeClassRow(Writer out, JCLPackage pkg, JCLClass cls, boolean index) throws IOException {
        int implemented = 0;
        for (JCLItem item : cls.items) {
            if (item.status != JCLStatus.MISSING) {
                ++implemented;
            }
        }
        String type;
        switch (cls.type) {
            case INTERFACE:
                type = "interface";
                break;
            case ANNOTATION:
                type = "annotation";
                break;
            case ENUM:
                type = "enum";
                break;
            default:
                type = "class";
                break;
        }
        String qualifiedName = pkg.name + "." + cls.name;
        String link = (index ? "classes/" : "../classes/") + qualifiedName + ".html";
        String coverage = cls.items.isEmpty() ? "—" : implemented + "/" + cls.items.size()
                + " members · " + (implemented * 100 / cls.items.size()) + "%";
        writeRow(out, type + " type", link, cls.status, escape(index ? qualifiedName : cls.name), coverage);
    }

    private void writeRow(Writer out, String type, String link, JCLStatus status, String name,
            String coverage) throws IOException {
        String label;
        if (status == JCLStatus.MISSING) {
            label = "Missing";
        } else if (status == JCLStatus.PARTIAL) {
            label = coverage == null ? "Inherited" : "Partial";
        } else {
            label = coverage == null ? "Present" : "Complete";
        }
        out.write("<tr class=\"" + label + "\"><td><div class=\"" + type + "\">");
        if (link != null) {
            out.write("<a href=\"" + link + "\">");
        }
        out.write(name);
        if (link != null) {
            out.write("</a>");
        }
        out.write("</div></td><td><span>" + label + "</span></td>");
        out.write("<td>" + (coverage != null ? coverage : "") + "</td></tr>\n");
    }

    private String escape(String string) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < string.length(); ++i) {
            char ch = string.charAt(i);
            switch (ch) {
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                default:
                    sb.append(ch);
                    break;
            }
        }
        return sb.toString();
    }
}
