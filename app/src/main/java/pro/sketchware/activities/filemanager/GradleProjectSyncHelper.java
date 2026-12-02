package pro.sketchware.activities.filemanager;

import android.content.Context;

import java.io.File;
import java.util.HashMap;

import a.a.a.ProjectBuilder;
import a.a.a.eC;
import a.a.a.hC;
import a.a.a.iC;
import a.a.a.kC;
import a.a.a.lC;
import a.a.a.wq;
import a.a.a.yB;
import a.a.a.yq;
import pro.sketchware.utility.FilePathUtil;
import pro.sketchware.utility.FileUtil;

public final class GradleProjectSyncHelper {
    private GradleProjectSyncHelper() {
    }

    public static boolean isGradleProjectInitialized(String scId) {
        File gradleRoot = new File(wq.d(scId));
        return new File(gradleRoot, "build.gradle").isFile()
                && new File(gradleRoot, "app/build.gradle").isFile();
    }

    public static void syncGradleProject(Context context, String scId) throws Exception {
        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata == null) {
            throw new IllegalStateException("Project metadata not found for sc_id=" + scId);
        }

        yq projectMetadata = new yq(context.getApplicationContext(), wq.d(scId), metadata);

        hC hCVar = new hC(scId);
        kC kCVar = new kC(scId);
        eC eCVar = new eC(scId);
        iC iCVar = new iC(scId);
        hCVar.i();
        kCVar.s();
        eCVar.g();
        eCVar.e();
        iCVar.i();

        projectMetadata.a(context.getApplicationContext(), wq.e("600"));

        ProjectBuilder builder = new ProjectBuilder(context, projectMetadata);
        projectMetadata.a(iCVar, hCVar, eCVar, yq.ExportType.ANDROID_STUDIO);
        builder.buildBuiltInLibraryInformation();
        projectMetadata.b(hCVar, eCVar, iCVar, builder.getBuiltInLibraryManager());

        if (yB.a(metadata, "custom_icon")) {
            projectMetadata.aa(wq.e() + File.separator + scId + File.separator + "mipmaps");
            if (yB.a(metadata, "isIconAdaptive", false)) {
                projectMetadata.createLauncherIconXml("""
                        <?xml version="1.0" encoding="utf-8"?>
                        <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android" >
                        <background android:drawable="@mipmap/ic_launcher_background"/>
                        <foreground android:drawable="@mipmap/ic_launcher_foreground"/>
                        <monochrome android:drawable="@mipmap/ic_launcher_monochrome"/>
                        </adaptive-icon>""");
            } else {
                projectMetadata.a(wq.e() + File.separator + scId + File.separator + "icon.png");
            }
        }
        projectMetadata.a();
        kCVar.b(projectMetadata.resDirectoryPath + File.separator + "drawable-xhdpi");
        kCVar.c(projectMetadata.resDirectoryPath + File.separator + "raw");
        kCVar.a(projectMetadata.assetsPath + File.separator + "fonts");
        projectMetadata.f();

        FilePathUtil util = new FilePathUtil();
        File pathJava = new File(util.getPathJava(scId));
        File pathResources = new File(util.getPathResource(scId));
        File pathAssets = new File(util.getPathAssets(scId));
        File pathNativeLibraries = new File(util.getPathNativelibs(scId));

        if (pathJava.exists()) {
            FileUtil.copyDirectory(pathJava, new File(projectMetadata.javaFilesPath + File.separator + projectMetadata.packageNameAsFolders));
        }
        if (pathResources.exists()) {
            FileUtil.copyDirectory(pathResources, new File(projectMetadata.resDirectoryPath));
        }
        String pathProguard = util.getPathProguard(scId);
        if (FileUtil.isExistFile(pathProguard)) {
            FileUtil.copyFile(pathProguard, projectMetadata.proguardFilePath);
        }
        if (pathAssets.exists()) {
            FileUtil.copyDirectory(pathAssets, new File(projectMetadata.assetsPath));
        }
        if (pathNativeLibraries.exists()) {
            FileUtil.copyDirectory(pathNativeLibraries, new File(projectMetadata.generatedFilesPath, "jniLibs"));
        }
    }
}
