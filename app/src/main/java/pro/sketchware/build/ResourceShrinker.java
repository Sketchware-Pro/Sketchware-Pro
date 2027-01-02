package pro.sketchware.build;

import com.android.aapt.Resources;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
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
 * and uses DEX strings, compiled resource IDs from DEX code, and compiled XML references as
 * reachability roots.
 */
public final class ResourceShrinker {

    private ResourceShrinker() {
    }

    public static boolean shrink(
            File aapt2, File protoApk, java.util.List<File> dexFiles, boolean convertToBinary) {
        File shrunkProto = new File(protoApk.getParentFile(), "resources-shrunk.zip");
        try {
            Resources.ResourceTable table;
            Set<Integer> xmlRefIds = new HashSet<>();
            Set<String> xmlRefNames = new HashSet<>();
            try (ZipFile zf = new ZipFile(protoApk)) {
                ZipEntry pb = zf.getEntry("resources.pb");
                if (pb == null) return false;
                table = Resources.ResourceTable.parseFrom(zf.getInputStream(pb));
                Enumeration<? extends ZipEntry> entries = zf.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (entry.getName().endsWith(".xml")) {
                        try {
                            Resources.XmlNode xml =
                                    Resources.XmlNode.parseFrom(zf.getInputStream(entry));
                            collectXmlReferences(xml, xmlRefIds, xmlRefNames);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            Map<Integer, String> idToKey = new HashMap<>();
            Map<String, Set<String>> depsByResource = new HashMap<>();
            Map<String, Set<String>> filesByResource = new HashMap<>();
            Set<String> allResources = new HashSet<>();
            Set<Integer> appPackageIds = new HashSet<>();
            for (Resources.Package pkg : table.getPackageList()) {
                int pkgId = pkg.hasPackageId() ? pkg.getPackageId().getId() : 0;
                if (pkgId != 0 && !"android".equals(pkg.getPackageName())) {
                    appPackageIds.add(pkgId);
                }
                String pkgName = pkg.getPackageName() + ":";
                for (Resources.Type type : pkg.getTypeList()) {
                    int typeId = type.hasTypeId() ? type.getTypeId().getId() : 0;
                    String typeName = type.getName();
                    for (Resources.Entry entry : type.getEntryList()) {
                        int entryId = entry.hasEntryId() ? entry.getEntryId().getId() : 0;
                        String key = pkgName + typeName + "/" + entry.getName();
                        allResources.add(key);
                        if (pkgId != 0 && typeId != 0 && entry.hasEntryId()) {
                            idToKey.put((pkgId << 24) | (typeId << 16) | entryId, key);
                        }
                        Set<String> deps = new HashSet<>();
                        Set<String> files = new HashSet<>();
                        for (Resources.ConfigValue cv : entry.getConfigValueList()) {
                            if (!cv.hasValue()) continue;
                            collectValueReferences(cv.getValue(), pkgName, idToKey, deps, files);
                        }
                        depsByResource.put(key, deps);
                        filesByResource.put(key, files);
                    }
                }
            }
            if (appPackageIds.isEmpty()) appPackageIds.add(0x7f);

            Set<String> dexStrings = collectDexStrings(dexFiles);
            Set<Integer> dexRefIds = collectDexResourceIds(dexFiles, appPackageIds, idToKey);

            Set<String> reachable = new HashSet<>();
            Deque<String> queue = new ArrayDeque<>();
            for (Resources.Package pkg : table.getPackageList()) {
                String pkgName = pkg.getPackageName() + ":";
                for (Resources.Type type : pkg.getTypeList()) {
                    int typeId = type.hasTypeId() ? type.getTypeId().getId() : 0;
                    String typeName = type.getName();
                    for (Resources.Entry entry : type.getEntryList()) {
                        int entryId = entry.hasEntryId() ? entry.getEntryId().getId() : 0;
                        int pkgId = pkg.hasPackageId() ? pkg.getPackageId().getId() : 0;
                        int id = (pkgId << 24) | (typeId << 16) | entryId;
                        String key = pkgName + typeName + "/" + entry.getName();
                        if (typeName.equals("attr")
                                || typeName.equals("id")
                                || dexStrings.contains(entry.getName())
                                || dexStrings.contains(typeName + "/" + entry.getName())
                                || dexStrings.contains(key)
                                || dexRefIds.contains(id)
                                || xmlRefIds.contains(id)
                                || xmlRefNames.contains(key)
                                || xmlRefNames.contains(typeName + "/" + entry.getName())) {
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
            for (int pi = 0; pi < pruned.getPackageCount(); pi++) {
                Resources.Package.Builder pkg = pruned.getPackageBuilder(pi);
                String pkgName = pkg.getPackageName() + ":";
                for (int ti = 0; ti < pkg.getTypeCount(); ti++) {
                    Resources.Type.Builder type = pkg.getTypeBuilder(ti);
                    List<Resources.Entry> keep = new ArrayList<>();
                    for (Resources.Entry e : type.getEntryList()) {
                        String key = pkgName + type.getName() + "/" + e.getName();
                        if (reachable.contains(key)) keep.add(e);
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

    /**
     * Reads the string table of every given DEX file. Every DEX that ends up in the APK has to be
     * scanned, not just the app's own output, because a resource referenced only from library code
     * is still used at runtime.
     */
    private static Set<String> collectDexStrings(List<File> dexFiles) {
        Set<String> out = new HashSet<>();
        if (dexFiles == null) return out;
        for (File dex : dexFiles) {
            if (dex == null || !dex.isFile()) continue;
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

    /**
     * Collects compiled resource IDs from DEX bytecode. R8 inlines R class fields into {@code const}
     * and {@code const/high16} instructions, and resource ID arrays are stored in packed
     * {@code fill-array-data} blocks, so IDs are read directly from the DEX bytes. Only IDs that
     * exist in this APK's resource table are kept.
     */
    private static Set<Integer> collectDexResourceIds(
            List<File> dexFiles, Set<Integer> appPackageIds, Map<Integer, String> idToKey) {
        Set<Integer> ids = new HashSet<>();
        if (dexFiles == null) return ids;
        for (File dex : dexFiles) {
            if (dex == null || !dex.isFile()) continue;
            try {
                byte[] b = Files.readAllBytes(dex.toPath());
                if (b.length < 0x40) continue;
                ByteBuffer buf = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
                if (buf.getInt(0) != 0x0a786564) continue;
                for (int p = 0; p + 4 <= b.length; p += 2) {
                    int word = (b[p] & 0xff)
                            | ((b[p + 1] & 0xff) << 8)
                            | ((b[p + 2] & 0xff) << 16)
                            | ((b[p + 3] & 0xff) << 24);
                    if (!appPackageIds.contains((word >>> 24) & 0xff)) continue;
                    if (idToKey.containsKey(word)) ids.add(word);
                    int high16 = word & 0xffff0000;
                    if (idToKey.containsKey(high16)) ids.add(high16);
                }
            } catch (IOException ignored) {
            }
        }
        return ids;
    }

    private static void collectXmlReferences(
            Resources.XmlNode xml, Set<Integer> ids, Set<String> names) {
        if (!xml.hasElement()) return;
        Resources.XmlElement element = xml.getElement();
        for (Resources.XmlAttribute attr : element.getAttributeList()) {
            if (attr.hasCompiledItem() && attr.getCompiledItem().hasRef()) {
                Resources.Reference ref = attr.getCompiledItem().getRef();
                if (ref.getId() != 0) ids.add(ref.getId());
                if (!ref.getName().isEmpty()) names.add(ref.getName());
            }
        }
        for (Resources.XmlNode child : element.getChildList()) {
            collectXmlReferences(child, ids, names);
        }
    }

    private static String resolveReference(
            Resources.Reference ref, String owningPkgName, Map<Integer, String> idToKey) {
        if (ref.getId() != 0) {
            String byId = idToKey.get(ref.getId());
            if (byId != null) return byId;
        }
        String name = ref.getName();
        if (name.isEmpty()) return null;
        if (name.startsWith("@") || name.startsWith("?")) name = name.substring(1);
        if (name.indexOf(':') < 0) return owningPkgName + name;
        return name;
    }

    private static void addReference(
            Resources.Reference ref,
            String owningPkgName,
            Map<Integer, String> idToKey,
            Set<String> deps) {
        String key = resolveReference(ref, owningPkgName, idToKey);
        if (key != null) deps.add(key);
    }

    private static void collectValueReferences(
            Resources.Value value,
            String owningPkgName,
            Map<Integer, String> idToKey,
            Set<String> deps,
            Set<String> files) {
        if (value.hasItem()) {
            Resources.Item item = value.getItem();
            if (item.hasRef()) addReference(item.getRef(), owningPkgName, idToKey, deps);
            if (item.hasFile()) files.add(item.getFile().getPath());
        }
        if (!value.hasCompoundValue()) return;
        Resources.CompoundValue cv = value.getCompoundValue();
        if (cv.hasStyle()) {
            addReference(cv.getStyle().getParent(), owningPkgName, idToKey, deps);
            for (Resources.Style.Entry e : cv.getStyle().getEntryList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) {
                        addReference(e.getItem().getRef(), owningPkgName, idToKey, deps);
                    }
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
        if (cv.hasArray()) {
            for (Resources.Array.Element e : cv.getArray().getElementList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) {
                        addReference(e.getItem().getRef(), owningPkgName, idToKey, deps);
                    }
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
        if (cv.hasPlural()) {
            for (Resources.Plural.Entry e : cv.getPlural().getEntryList()) {
                if (e.hasItem()) {
                    if (e.getItem().hasRef()) {
                        addReference(e.getItem().getRef(), owningPkgName, idToKey, deps);
                    }
                    if (e.getItem().hasFile()) files.add(e.getItem().getFile().getPath());
                }
            }
        }
    }
}
