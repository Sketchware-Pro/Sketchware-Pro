package pro.sketchware.build;

import com.android.aapt.Resources;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import pro.sketchware.utility.BinaryExecutor;

/**
 * Removes unreachable resource entries from a proto-format resources APK, then converts it back
 * to the binary format Android loads. Operates on the protobuf resource table produced by AAPT2
 * and uses DEX strings plus compiled XML references as reachability roots.
 */
public final class ResourceShrinker {

    private ResourceShrinker() {
    }

    public static boolean shrink(
            File aapt2, File protoApk, File dexDirectory, boolean convertToBinary) {
        File shrunkProto = new File(protoApk.getParentFile(), "resources-shrunk.zip");
        try {
            Set<String> dexStrings = collectDexStrings(dexDirectory);
            Resources.ResourceTable table;
            Set<String> rootNames = new HashSet<>(dexStrings);
            Set<String> xmlRefs = new HashSet<>();
            try (ZipFile zf = new ZipFile(protoApk)) {
                ZipEntry pb = zf.getEntry("resources.pb");
                if (pb == null) return false;
                table = Resources.ResourceTable.parseFrom(zf.getInputStream(pb));
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (name.endsWith(".xml")) {
                        try {
                            Resources.XmlNode xml =
                                    Resources.XmlNode.parseFrom(zf.getInputStream(entry));
                            collectXmlReferences(xml, xmlRefs);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
            for (String ref : xmlRefs) {
                int slash = ref.indexOf('/');
                if (slash > 0) {
                    rootNames.add(ref.substring(slash + 1));
                } else {
                    rootNames.add(ref);
                }
            }

            Map<String, Set<String>> depsByResource = new HashMap<>();
            Map<String, Set<String>> filesByResource = new HashMap<>();
            Set<String> allResources = new HashSet<>();
            for (Resources.Package pkg : table.getPackageList()) {
                String pkgName = pkg.getPackageName() + ":";
                for (Resources.Type type : pkg.getTypeList()) {
                    String typeName = type.getName();
                    for (Resources.Entry entry : type.getEntryList()) {
                        String key = pkgName + typeName + "/" + entry.getName();
                        allResources.add(key);
                        Set<String> deps = new HashSet<>();
                        Set<String> files = new HashSet<>();
                        for (Resources.ConfigValue cv : entry.getConfigValueList()) {
                            if (!cv.hasValue()) continue;
                            collectValueReferences(cv.getValue(), deps, files);
                        }
                        depsByResource.put(key, deps);
                        filesByResource.put(key, files);
                    }
                }
            }

            Set<String> reachable = new HashSet<>();
            Deque<String> queue = new ArrayDeque<>();
            for (Resources.Package pkg : table.getPackageList()) {
                String pkgName = pkg.getPackageName() + ":";
                for (Resources.Type type : pkg.getTypeList()) {
                    String typeName = type.getName();
                    for (Resources.Entry entry : type.getEntryList()) {
                        String key = pkgName + typeName + "/" + entry.getName();
                        if (typeName.equals("attr")
                                || typeName.equals("id")
                                || rootNames.contains(entry.getName())
                                || rootNames.contains(typeName + "/" + entry.getName())
                                || rootNames.contains(key)
                                || xmlRefs.contains(key)) {
                            if (reachable.add(key)) queue.add(key);
                        }
                    }
                }
            }
            while (!queue.isEmpty()) {
                for (String dep : depsByResource.getOrDefault(queue.remove(), java.util.Collections.emptySet())) {
                    if (allResources.contains(dep) && reachable.add(dep)) queue.add(dep);
                }
            }

            Set<String> usedFiles = new HashSet<>();
            for (String key : reachable) {
                usedFiles.addAll(filesByResource.getOrDefault(key, java.util.Collections.emptySet()));
            }
            // Manifest and raw resource files are always kept.
            try (ZipFile zf = new ZipFile(protoApk)) {
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    String n = entries.nextElement().getName();
                    if (n.startsWith("res/raw/") || n.startsWith("res/xml/")) usedFiles.add(n);
                }
            }

            Resources.ResourceTable.Builder pruned = table.toBuilder();
            int removed = 0;
            for (int pi = 0; pi < pruned.getPackageCount(); pi++) {
                Resources.Package.Builder pkg = pruned.getPackageBuilder(pi);
                String pkgName = pkg.getPackageName() + ":";
                for (int ti = 0; ti < pkg.getTypeCount(); ti++) {
                    Resources.Type.Builder type = pkg.getTypeBuilder(ti);
                    List<Resources.Entry> keep = new ArrayList<>();
                    for (Resources.Entry e : type.getEntryList()) {
                        String key = pkgName + type.getName() + "/" + e.getName();
                        if (reachable.contains(key)) keep.add(e);
                        else removed++;
                    }
                    type.clearEntry().addAllEntry(keep);
                }
            }

            try (ZipFile zf = new ZipFile(protoApk);
                 ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(shrunkProto))) {
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (name.startsWith("res/") && !usedFiles.contains(name)) continue;
                    zos.putNextEntry(new ZipEntry(name));
                    if (name.equals("resources.pb")) {
                        pruned.build().writeTo(zos);
                    } else {
                        zf.getInputStream(entry).transferTo(zos);
                    }
                    zos.closeEntry();
                }
            }

            if (convertToBinary) {
                File binary = new File(protoApk.getParentFile(), "resources-shrunk-binary.zip");
                ArrayList<String> cmd = new ArrayList<>();
                cmd.add(aapt2.getAbsolutePath());
                cmd.add("convert");
                cmd.add("--output-format");
                cmd.add("binary");
                cmd.add("-o");
                cmd.add(binary.getAbsolutePath());
                cmd.add(shrunkProto.getAbsolutePath());
                BinaryExecutor executor = new BinaryExecutor();
                executor.setCommands(cmd);
                String error = executor.execute();
                if (!binary.exists() || binary.length() == 0
                        || (error != null && error.contains("error:"))) {
                    return false;
                }
                if (!binary.renameTo(protoApk)) {
                    Files.copy(binary.toPath(), protoApk.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                if (!shrunkProto.renameTo(protoApk)) {
                    Files.copy(shrunkProto.toPath(), protoApk.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
            return true;
        } catch (Throwable t) {
            t.printStackTrace();
            return false;
        } finally {
            shrunkProto.delete();
            new File(protoApk.getParentFile(), "resources-shrunk-binary.zip").delete();
        }
    }

    public static void convertToBinary(File aapt2, File protoApk) {
        File binary = new File(protoApk.getParentFile(), "resources-converted-binary.zip");
        ArrayList<String> cmd = new ArrayList<>();
        cmd.add(aapt2.getAbsolutePath());
        cmd.add("convert");
        cmd.add("--output-format");
        cmd.add("binary");
        cmd.add("-o");
        cmd.add(binary.getAbsolutePath());
        cmd.add(protoApk.getAbsolutePath());
        BinaryExecutor executor = new BinaryExecutor();
        executor.setCommands(cmd);
        executor.execute();
        if (binary.exists()) {
            try {
                Files.copy(binary.toPath(), protoApk.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
            binary.delete();
        }
    }

    private static Set<String> collectDexStrings(File dexDirectory) {
        Set<String> out = new HashSet<>();
        File[] dexes = dexDirectory.listFiles((d, n) -> n.endsWith(".dex"));
        if (dexes == null) return out;
        for (File dex : dexes) {
            try {
                byte[] b = Files.readAllBytes(dex.toPath());
                if (b.length < 0x40) continue;
                ByteBuffer buf = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
                if (buf.getInt(0) != 0x0a786564) continue;
                int size = buf.getInt(0x38);
                int off = buf.getInt(0x3c);
                for (int i = 0; i < size; i++) {
                    int p = buf.getInt(off + i * 4);
                    if (p < 0 || p >= b.length) continue;
                    int len = 0, shift = 0;
                    byte c;
                    do {
                        if (p >= b.length) break;
                        c = b[p++];
                        len |= (c & 0x7f) << shift;
                        shift += 7;
                    } while ((c & 0x80) != 0);
                    if (len > 0 && p + len <= b.length) {
                        out.add(new String(b, p, len, StandardCharsets.UTF_8));
                    }
                }
            } catch (IOException ignored) {
            }
        }
        return out;
    }

    private static void collectXmlReferences(Resources.XmlNode xml, Set<String> out) {
        if (!xml.hasElement()) return;
        Resources.XmlElement element = xml.getElement();
        for (Resources.XmlAttribute attr : element.getAttributeList()) {
            if (attr.hasCompiledItem() && attr.getCompiledItem().hasRef()) {
                String name = attr.getCompiledItem().getRef().getName();
                if (!name.isEmpty()) out.add(name);
            }
        }
        for (Resources.XmlNode child : element.getChildList()) collectXmlReferences(child, out);
    }

    private static void collectValueReferences(
            Resources.Value value, Set<String> deps, Set<String> files) {
        if (value.hasItem()) {
            Resources.Item item = value.getItem();
            if (item.hasRef()) {
                String name = item.getRef().getName();
                if (!name.isEmpty()) deps.add(name);
            }
            if (item.hasFile()) files.add(item.getFile().getPath());
        }
        if (!value.hasCompoundValue()) return;
        Resources.CompoundValue cv = value.getCompoundValue();
        if (cv.hasStyle()) {
            String parent = cv.getStyle().getParent().getName();
            if (!parent.isEmpty()) deps.add(parent);
            for (Resources.Style.Entry e : cv.getStyle().getEntryList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) deps.add(e.getItem().getRef().getName());
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
        if (cv.hasArray()) {
            for (Resources.Array.Element e : cv.getArray().getElementList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) deps.add(e.getItem().getRef().getName());
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
        if (cv.hasPlural()) {
            for (Resources.Plural.Entry e : cv.getPlural().getEntryList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) deps.add(e.getItem().getRef().getName());
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
    }
}
