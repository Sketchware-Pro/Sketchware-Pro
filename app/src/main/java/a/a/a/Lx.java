package a.a.a;

import android.text.TextUtils;

import com.besome.sketch.beans.ComponentBean;
import com.besome.sketch.beans.ViewBean;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipFile;

import mod.agus.jcoderz.editor.event.ManageEvent;
import mod.agus.jcoderz.editor.manage.library.locallibrary.ManageLocalLibrary;
import mod.agus.jcoderz.handle.component.ConstVarComponent;
import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.moreblock.ReturnMoreblockManager;
import mod.hey.studios.project.proguard.ProguardHandler;
import mod.hey.studios.util.Helper;
import mod.hilal.saif.components.ComponentsHandler;
import mod.jbk.build.BuiltInLibraries;
import mod.jbk.editor.manage.library.ExcludeBuiltInLibrariesActivity;
import mod.pranav.viewbinding.ViewBindingBuilder;
import pro.sketchware.utility.FileUtil;

public class Lx {

    /**
     * Old Guava releases bundle ListenableFuture, which current AndroidX also pulls in as a
     * separate artifact. Gradle then reports a duplicate class unless that artifact is excluded.
     */
    private static boolean localLibraryProvidesListenableFuture(String scId) {
        for (HashMap<String, Object> library : new ManageLocalLibrary(scId).list) {
            Object jarPath = library.get("jarPath");
            if (!(jarPath instanceof String path)) continue;
            try (ZipFile jar = new ZipFile(path)) {
                if (jar.getEntry("com/google/common/util/concurrent/ListenableFuture.class") != null) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    /** True when a local library already supplies a Maven replacement for a built-in module. */
    private static boolean localLibraryProvidesMavenDependency(String scId, String coordinatePrefix) {
        String localLibFile = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + scId + "/local_library";
        String fileContent = FileUtil.readFile(localLibFile);
        if (fileContent.isEmpty()) {
            return false;
        }
        ArrayList<HashMap<String, Object>> localLibraries = new Gson().fromJson(fileContent, Helper.TYPE_MAP_LIST);
        if (localLibraries == null) {
            return false;
        }
        for (HashMap<String, Object> library : localLibraries) {
            Object dependency = library.get("dependency");
            if (dependency instanceof String coordinate && coordinate.startsWith(coordinatePrefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return Content of a <code>settings.gradle</code> file, with indentation
     */
    public static String a() {
        return "include ':app'\r\n";
    }

    /**
     * @return Content of a <code>build.gradle</code> file for the module ':app', with indentation
     */
    public static String getBuildGradleString(int compileSdkVersion, int minSdkVersion, String targetSdkVersion, jq metadata, boolean isViewBindingEnabled) {
        List<BuiltInLibraries.BuiltInLibrary> excludedLibraries =
                ExcludeBuiltInLibrariesActivity.isExcludingEnabled(metadata.sc_id)
                        ? ExcludeBuiltInLibrariesActivity.getExcludedLibraries(metadata.sc_id)
                        : Collections.emptyList();
        StringBuilder content = new StringBuilder("plugins {\r\n" +
                "id 'com.android.application'\r\n" +
                "}\r\n" +
                "\r\n" +
                "android {\r\n" +
                "compileSdk " + compileSdkVersion + "\r\n" +
                "\r\n");
        if (new BuildSettings(metadata.sc_id)
                .getValue(BuildSettings.SETTING_NO_HTTP_LEGACY, BuildSettings.SETTING_GENERIC_VALUE_FALSE)
                .equals(BuildSettings.SETTING_GENERIC_VALUE_FALSE)) {
            content.append("""
                    useLibrary 'org.apache.http.legacy'\r
                    \r
                    """);
        }
        boolean shrinkEnabled = new ProguardHandler(metadata.sc_id).isShrinkingEnabled();
        boolean shrinkResourcesEnabled = shrinkEnabled
                && new ProguardHandler(metadata.sc_id).isShrinkResourcesEnabled();
        content.append("defaultConfig {\r\n" + "applicationId \"")
                .append(metadata.packageName)
                .append("\"\r\n")
                .append("namespace \"")
                .append(metadata.packageName)
                .append("\"\r\n")
                .append("minSdkVersion ")
                .append(minSdkVersion)
                .append("\r\n")
                .append("targetSdkVersion ")
                .append(targetSdkVersion)
                .append("\r\n")
                .append("versionCode ")
                .append(metadata.versionCode)
                .append("\r\n")
                .append("versionName \"")
                .append(metadata.versionName)
                .append("\"\r\n")
                .append("}\r\n")
                .append("\r\n")
                .append("buildTypes {\r\n")
                .append("release {\r\n")
                .append("minifyEnabled ").append(shrinkEnabled).append("\r\n")
                .append("shrinkResources ").append(shrinkResourcesEnabled).append("\r\n")
                .append("proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'\r\n")
                .append("}\r\n")
                .append("}\r\n")
                .append("\r\n")
                .append("packaging {\r\n")
                .append("resources {\r\n")
                .append("excludes += ['META-INF/*.version']\r\n")
                .append("}\r\n")
                .append("}\r\n");

        if (isViewBindingEnabled) {
            content.append("buildFeatures {\r\n viewBinding true\r\n}\r\n");
        }

        content.append("}\r\n")
                .append("\r\n");

        /* When a built-in is excluded and replaced by a local AAR, Gradle would otherwise pull the
         * old version transitively and hit duplicate classes. */
        String[][] replacedModules = {
                {BuiltInLibraries.ANDROIDX_CUSTOMVIEW, "androidx.customview", "customview"},
                {BuiltInLibraries.ANDROIDX_CUSTOMVIEW_POOLINGCONTAINER,
                        "androidx.customview", "customview-poolingcontainer"},
                {BuiltInLibraries.MATERIAL, "com.google.android.material", "material"},
                {BuiltInLibraries.ANDROIDX_CORE, "androidx.core", "core"}
        };
        boolean wroteExcludes = false;
        if (localLibraryProvidesListenableFuture(metadata.sc_id)) {
            content.append("configurations.all {\r\n");
            content.append("exclude group: 'com.google.guava', module: 'listenablefuture'\r\n");
            wroteExcludes = true;
        }
        for (String[] module : replacedModules) {
            if (isLibraryNotExcluded(module[0], excludedLibraries)) continue;
            /* A Maven replacement resolves the coordinate itself; a configuration-wide
             * exclusion would remove that direct dependency too. */
            if (localLibraryProvidesMavenDependency(metadata.sc_id,
                    module[1] + ":" + module[2] + ":")) continue;
            if (!wroteExcludes) {
                content.append("configurations.all {\r\n");
                wroteExcludes = true;
            }
            content.append("exclude group: '").append(module[1]).append("', module: '")
                    .append(module[2]).append("'\r\n");
        }
        if (wroteExcludes) content.append("}\r\n\r\n");

        content.append("dependencies {\r\n")
                .append("implementation fileTree(dir: 'libs', include: ['*.jar'])\r\n");

        if (metadata.g) {
            if (isLibraryNotExcluded(BuiltInLibraries.ANDROIDX_APPCOMPAT, excludedLibraries)) {
                content.append("implementation 'androidx.appcompat:appcompat:1.7.1'\r\n");
            }
            if (isLibraryNotExcluded(BuiltInLibraries.MATERIAL, excludedLibraries)) {
                content.append("implementation 'com.google.android.material:material:1.12.0'\r\n");
            }
        }

        String[][] androidXLibraries = {
                {BuiltInLibraries.ANDROIDX_ACTIVITY, "androidx.activity:activity:1.11.0"},
                {BuiltInLibraries.ANDROIDX_CARDVIEW, "androidx.cardview:cardview:1.0.0"},
                {BuiltInLibraries.ANDROIDX_CONSTRAINTLAYOUT, "androidx.constraintlayout:constraintlayout:2.2.1"},
                {BuiltInLibraries.ANDROIDX_COORDINATORLAYOUT, "androidx.coordinatorlayout:coordinatorlayout:1.3.0"},
                {BuiltInLibraries.ANDROIDX_CORE, "androidx.core:core:1.17.0"},
                {BuiltInLibraries.ANDROIDX_CORE_KTX, "androidx.core:core-ktx:1.17.0"},
                {BuiltInLibraries.ANDROIDX_DRAWERLAYOUT, "androidx.drawerlayout:drawerlayout:1.1.1"},
                {BuiltInLibraries.ANDROIDX_FRAGMENT, "androidx.fragment:fragment:1.6.1"},
                {BuiltInLibraries.ANDROIDX_LIFECYCLE_RUNTIME, "androidx.lifecycle:lifecycle-runtime:2.6.2"},
                {BuiltInLibraries.ANDROIDX_LIFECYCLE_VIEWMODEL, "androidx.lifecycle:lifecycle-viewmodel:2.6.2"},
                {BuiltInLibraries.ANDROIDX_RECYCLERVIEW, "androidx.recyclerview:recyclerview:1.4.0"},
                {BuiltInLibraries.ANDROIDX_SAVEDSTATE, "androidx.savedstate:savedstate:1.2.1"},
                {BuiltInLibraries.ANDROIDX_TRANSITION, "androidx.transition:transition:1.5.0"},
                {BuiltInLibraries.ANDROIDX_VIEWPAGER, "androidx.viewpager:viewpager:1.0.0"},
                {BuiltInLibraries.ANDROIDX_VIEWPAGER2, "androidx.viewpager2:viewpager2:1.1.0-beta02"}
        };
        for (String[] library : androidXLibraries) {
            if (isLibraryNotExcluded(library[0], excludedLibraries)) {
                content.append("implementation '").append(library[1]).append("'\r\n");
            }
        }

        if (metadata.isFirebaseEnabled || metadata.x.isFCMUsed) {
            content.append("implementation platform('com.google.firebase:firebase-bom:34.1.0')\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.FIREBASE_AUTH, excludedLibraries) && metadata.isFirebaseAuthUsed) {
            content.append("implementation 'com.google.firebase:firebase-auth'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.FIREBASE_DATABASE, excludedLibraries) && metadata.isFirebaseDatabaseUsed) {
            content.append("implementation 'com.google.firebase:firebase-database'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.FIREBASE_STORAGE, excludedLibraries) && metadata.isFirebaseStorageUsed) {
            content.append("implementation 'com.google.firebase:firebase-storage'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.PLAY_SERVICES_ADS, excludedLibraries) && metadata.isAdMobEnabled) {
            content.append("implementation 'com.google.android.gms:play-services-ads:23.4.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.PLAY_SERVICES_MAPS, excludedLibraries) && metadata.isMapUsed) {
            content.append("implementation 'com.google.android.gms:play-services-maps:17.0.1'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.GLIDE, excludedLibraries) && metadata.isGlideUsed) {
            content.append("implementation 'com.github.bumptech.glide:glide:4.16.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.GSON, excludedLibraries) && metadata.isGsonUsed) {
            content.append("implementation 'com.google.code.gson:gson:2.11.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.OKHTTP_ANDROID, excludedLibraries) && metadata.isHttp3Used) {
            content.append("implementation 'com.squareup.okhttp3:okhttp:4.12.0'\r\n");
        }

        ConstVarComponent extraMetadata = metadata.x;
        if (isLibraryNotExcluded(BuiltInLibraries.CIRCLEIMAGEVIEW, excludedLibraries) && extraMetadata.isCircleImageViewUsed) {
            content.append("implementation 'de.hdodenhof:circleimageview:3.1.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.ANDROID_YOUTUBE_PLAYER, excludedLibraries) && extraMetadata.isYoutubePlayerUsed) {
            content.append("implementation 'com.pierfrancescosoffritti:androidyoutubeplayer:10.0.5'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.CODEVIEW, excludedLibraries) && extraMetadata.isCodeViewUsed) {
            content.append("implementation 'br.tiagohm:codeview:0.4.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.LOTTIE, excludedLibraries) && extraMetadata.isLottieUsed) {
            content.append("implementation 'com.airbnb.android:lottie:6.5.2'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.OTPVIEW, excludedLibraries) && extraMetadata.isOTPViewUsed) {
            content.append("implementation 'affan.ahmad:otp:0.1.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.PATTERN_LOCK_VIEW, excludedLibraries) && extraMetadata.isPatternLockViewUsed) {
            content.append("implementation 'com.andrognito:patternlockview:1.0.0'\r\n");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.PLAY_SERVICES_AUTH, excludedLibraries) && extraMetadata.isFBGoogleUsed) {
            content.append("implementation 'com.google.android.gms:play-services-auth:19.0.0'");
        }

        if (isLibraryNotExcluded(BuiltInLibraries.FIREBASE_MESSAGING, excludedLibraries) && extraMetadata.isFCMUsed) {
            content.append("implementation 'com.google.firebase:firebase-messaging'");
        }

        String sc_id = metadata.sc_id;
        String local_lib_file = FileUtil.getExternalStorageDir() + "/.sketchware/data/" + sc_id + "/local_library";
        String fileContent = FileUtil.readFile(local_lib_file);

        if (!fileContent.isEmpty()) {
            Gson gson = new Gson();
            ArrayList<HashMap<String, Object>> localLibraries = gson.fromJson(fileContent, Helper.TYPE_MAP_LIST);
            if (localLibraries != null) {
                for (HashMap<String, Object> library : localLibraries) {
                    String dependency = (String) library.get("dependency");
                    if (dependency != null && !dependency.isEmpty()) {
                        content.append("implementation '").append(dependency).append("'\r\n");
                        continue;
                    }
                    /* Local libraries have no Maven coordinate; yq.generateGradleFiles() packages
                     * each extracted library as an AAR in app/libs so Gradle merges its resources. */
                    Object name = library.get("name");
                    Object jarPath = library.get("jarPath");
                    if (name instanceof String libraryName && jarPath instanceof String path
                            && !path.isEmpty()) {
                        content.append("implementation files('libs/")
                                .append(getLocalLibraryArchiveName(libraryName)).append("')\r\n");
                    }
                }
            }
        }

        return j(content + "}\r\n", false);
    }

    public static String getLocalLibraryArchiveName(String libraryName) {
        StringBuilder name = new StringBuilder();
        for (char c : libraryName.toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == '_') name.append(c);
            else name.append('_');
        }
        return name + ".aar";
    }

    private static boolean isLibraryNotExcluded(String libraryName, List<BuiltInLibraries.BuiltInLibrary> excludedLibraries) {
        var library = BuiltInLibraries.BuiltInLibrary.ofName(libraryName);
        return library.isPresent() && !excludedLibraries.contains(library.get());
    }

    /**
     * @return Code to be added to <code>onActivityResult</code> for a component
     */
    public static String getOnActivityResultCode(int componentId, String componentName, String onSuccessLogic, String onCancelledLogic) {
        String componentLogic = switch (componentId) {
            case ComponentBean.COMPONENT_TYPE_FILE_PICKER ->
                    "ArrayList<String> _filePath = new ArrayList<>();\r\n" +
                            "if (_data != null) {\r\n" +
                            "if (_data.getClipData() != null) {\r\n" +
                            "for (int _index = 0; _index < _data.getClipData().getItemCount(); _index++) {\r\n" +
                            "ClipData.Item _item = _data.getClipData().getItemAt(_index);\r\n" +
                            "_filePath.add(FileUtil.convertUriToFilePath(getApplicationContext(), _item.getUri()));\r\n" +
                            "}\r\n" +
                            "}\r\n" +
                            "else if (_data.getData() != null) {\r\n" +
                            "_filePath.add(FileUtil.convertUriToFilePath(getApplicationContext(), _data.getData()));\r\n" +
                            "}\r\n" +
                            "}";
            case ComponentBean.COMPONENT_TYPE_CAMERA ->
                    " String _filePath = _file_" + componentName + ".getAbsolutePath();\r\n";
            case ComponentBean.COMPONENT_TYPE_FIREBASE_AUTH_GOOGLE_LOGIN ->
                    "Task<GoogleSignInAccount> _task = GoogleSignIn.getSignedInAccountFromIntent(_data);\r\n";
            case 35 -> "String _filePath = file_" + componentName + ".getAbsolutePath();\r\n";
            default -> "";
        };

        return "case REQ_CD_" + componentName.toUpperCase(Locale.ROOT) + ":\r\n" +
                "if (_resultCode == Activity.RESULT_OK) {\r\n" +
                componentLogic + "\r\n" +
                onSuccessLogic + "\r\n" +
                "}\r\n" +
                "else {\r\n" +
                onCancelledLogic + "\r\n" +
                "}\r\n" +
                "break;";
    }

    /**
     * @return Code to initialize a widget
     */
    public static String getViewInitializerString(ViewBean bean) {
        String type;
        if (!bean.convert.isEmpty()) {
            type = bean.convert;
        } else {
            type = bean.getClassInfo().getClassName();
        }

        return "final " + type + " " + bean.id + " = _view.findViewById(R.id." + bean.id + ");";
    }

    /**
     * @param widgetName The list widget's name
     * @return The adapter's class name (e.g., List_filesAdapter from list_files)
     */
    public static String a(String widgetName, boolean isViewBindingEnabled) {
        if (isViewBindingEnabled)
            widgetName = ViewBindingBuilder.generateParameterFromId(widgetName);
        return widgetName.substring(0, 1).toUpperCase(Locale.ROOT) +
                widgetName.substring(1) +
                "Adapter";
    }

    /**
     * @return A component request code constant declaration
     */
    public static String getRequestCodeConstant(String componentName, int value) {
        return "public final int REQ_CD_" + componentName.toUpperCase(Locale.ROOT) + " = " + value + ";";
    }

    public static String getEventCode(String targetId, String eventName, String eventLogic) {
        return switch (eventName) {
            case "onClick" -> "@Override\r\n" +
                    "public void onClick(View _view) {\r\n"
                    + eventLogic + "\r\n" +
                    "}";
            case "onBackPressed" -> "@Override\r\n" +
                    "public void onBackPressed() {\r\n"
                    + eventLogic + "\r\n" +
                    "}";
            case "onPostCreate" -> "@Override\r\n" +
                    "protected void onPostCreate(Bundle _savedInstanceState) {\r\n" +
                    "super.onPostCreate(_savedInstanceState);\r\n"
                    + eventLogic + "\r\n" +
                    "}";
            case "onStart" -> "@Override\r\n" +
                    "public void onStart() {\r\n" +
                    "super.onStart();\r\n"
                    + eventLogic + "\r\n" +
                    "}";
            case "onStop" -> "@Override\r\n" +
                    "public void onStop() {\r\n" +
                    "super.onStop();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDestroy" -> "@Override\r\n" +
                    "public void onDestroy() {\r\n" +
                    "super.onDestroy();\r\n"
                    + eventLogic + "\r\n" +
                    "}";
            case "onResume" -> "@Override\r\n" +
                    "public void onResume() {\r\n" +
                    "super.onResume();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onPause" -> "@Override\r\n" +
                    "public void onPause() {\r\n" +
                    "super.onPause();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onCheckedChange" -> "@Override\r\n" +
                    "public void onCheckedChanged(CompoundButton _param1, boolean _param2) {\r\n" +
                    "final boolean _isChecked = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onItemSelected" -> "@Override\r\n" +
                    "public void onItemSelected(AdapterView<?> _param1, View _param2, int _param3, long _param4) {\r\n" +
                    "final int _position = _param3;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onNothingSelected" -> "@Override\r\n" +
                    "public void onNothingSelected(AdapterView<?> _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onItemClicked" -> "@Override\r\n" +
                    "public void onItemClick(AdapterView<?> _param1, View _param2, int _param3, long _param4) {\r\n" +
                    "final int _position = _param3;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onItemLongClicked" -> "@Override\r\n" +
                    "public boolean onItemLongClick(AdapterView<?> _param1, View _param2, int _param3, long _param4) {\r\n" +
                    "final int _position = _param3;\r\n" +
                    eventLogic + "\r\n" +
                    "return true;\r\n" +
                    "}";
            case "beforeTextChanged" -> "@Override\r\n" +
                    "public void beforeTextChanged(CharSequence _param1, int _param2, int _param3, int _param4) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "afterTextChanged" -> "@Override\r\n" +
                    "public void afterTextChanged(Editable _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onTextChanged" -> "@Override\r\n" +
                    "public void onTextChanged(CharSequence _param1, int _param2, int _param3, int _param4) {\r\n" +
                    "final String _charSeq = _param1.toString();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onProgressChanged" -> "@Override\r\n" +
                    "public void onProgressChanged(SeekBar _param1, int _param2, boolean _param3) {\r\n" +
                    "final int _progressValue = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onStartTrackingTouch" -> "@Override\r\n" +
                    "public void onStartTrackingTouch(SeekBar _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onStopTrackingTouch" ->
                // Why's the parameter named <code>_param2</code> even if it's the first parameter?
                    "@Override\r\n" +
                            "public void onStopTrackingTouch(SeekBar _param2) {\r\n" +
                            eventLogic + "\r\n" +
                            "}";
            case "onDateChange" -> "@Override\r\n" +
                    "public void onSelectedDayChange(CalendarView _param1, int _param2, int _param3, int _param4) {\r\n" +
                    "final int _year = _param2;\r\n" +
                    "final int _month = _param3;\r\n" +
                    "final int _day = _param4;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onPageStarted" -> "@Override\r\n" +
                    "public void onPageStarted(WebView _param1, String _param2, Bitmap _param3) {\r\n" +
                    "final String _url = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "super.onPageStarted(_param1, _param2, _param3);\r\n" +
                    "}";
            case "onPageFinished" -> "@Override\r\n" +
                    "public void onPageFinished(WebView _param1, String _param2) {\r\n" +
                    "final String _url = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "super.onPageFinished(_param1, _param2);\r\n" +
                    "}";
            case "onAnimationStart" -> "@Override\r\n" +
                    "public void onAnimationStart(Animator _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onAnimationCancel" -> "@Override\r\n" +
                    "public void onAnimationCancel(Animator _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onAnimationEnd" -> "@Override\r\n" +
                    "public void onAnimationEnd(Animator _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onAnimationRepeat" -> "@Override\r\n" +
                    "public void onAnimationRepeat(Animator _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onChildAdded" -> "@Override\r\n" +
                    "public void onChildAdded(DataSnapshot _param1, String _param2) {\r\n" +
                    "GenericTypeIndicator<HashMap<String, Object>> _ind = new GenericTypeIndicator<HashMap<String, Object>>() {};\r\n" +
                    "final String _childKey = _param1.getKey();\r\n" +
                    "final HashMap<String, Object> _childValue = _param1.getValue(_ind);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onChildChanged" -> "@Override\r\n" +
                    "public void onChildChanged(DataSnapshot _param1, String _param2) {\r\n" +
                    "GenericTypeIndicator<HashMap<String, Object>> _ind = new GenericTypeIndicator<HashMap<String, Object>>() {};\r\n" +
                    "final String _childKey = _param1.getKey();\r\n" +
                    "final HashMap<String, Object> _childValue = _param1.getValue(_ind);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onChildRemoved" -> "@Override\r\n" +
                    "public void onChildRemoved(DataSnapshot _param1) {\r\n" +
                    "GenericTypeIndicator<HashMap<String, Object>> _ind = new GenericTypeIndicator<HashMap<String, Object>>() {};\r\n" +
                    "final String _childKey = _param1.getKey();\r\n" +
                    "final HashMap<String, Object> _childValue = _param1.getValue(_ind);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onChildMoved" -> "@Override\r\n" +
                    "public void onChildMoved(DataSnapshot _param1, String _param2) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onCancelled" -> "@Override\r\n" +
                    "public void onCancelled(DatabaseError _param1) {\r\n" +
                    "final int _errorCode = _param1.getCode();\r\n" +
                    "final String _errorMessage = _param1.getMessage();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onSensorChanged" -> "@Override\r\n" +
                    "public void onSensorChanged(SensorEvent _param1) {\r\n" +
                    "float[] _rotationMatrix = new float[16];\r\n" +
                    "SensorManager.getRotationMatrixFromVector(_rotationMatrix, _param1.values);\r\n" +
                    "float[] _remappedRotationMatrix = new float[16];\r\n" +
                    "SensorManager.remapCoordinateSystem(_rotationMatrix, SensorManager.AXIS_X, SensorManager.AXIS_Z, _remappedRotationMatrix);\r\n" +
                    "float[] _orientations = new float[3];\r\n" +
                    "SensorManager.getOrientation(_remappedRotationMatrix, _orientations);\r\n" +
                    "for (int _i = 0; _i < 3; _i++) {\r\n" +
                    "_orientations[_i] = (float)(Math.toDegrees(_orientations[_i]));\r\n" +
                    "}\r\n" +
                    "final double _x = _orientations[0];\r\n" +
                    "final double _y = _orientations[1];\r\n" +
                    "final double _z = _orientations[2];\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onAccuracyChanged" -> "@Override\r\n" +
                    "public void onAccuracyChanged(Sensor _param1, int _param2) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onCreateUserComplete", "onSignInUserComplete" -> "@Override\r\n" +
                    "public void onComplete(Task<AuthResult> _param1) {\r\n" +
                    "final boolean _success = _param1.isSuccessful();\r\n" +
                    "final String _errorMessage = _param1.getException() != null ? _param1.getException().getMessage() : \"\";\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onResetPasswordEmailSent" -> "@Override\r\n" +
                    "public void onComplete(Task<Void> _param1) {\r\n" +
                    "final boolean _success = _param1.isSuccessful();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onUploadProgress" -> "@Override\r\n" +
                    "public void onProgress(UploadTask.TaskSnapshot _param1) {\r\n" +
                    "double _progressValue = (100.0 * _param1.getBytesTransferred()) / _param1.getTotalByteCount();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDownloadProgress" -> "@Override\r\n" +
                    "public void onProgress(FileDownloadTask.TaskSnapshot _param1) {\r\n" +
                    "double _progressValue = (100.0 * _param1.getBytesTransferred()) / _param1.getTotalByteCount();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onUploadSuccess" -> "@Override\r\n" +
                    "public void onComplete(Task<Uri> _param1) {\r\n" +
                    "final String _downloadUrl = _param1.getResult().toString();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDownloadSuccess" -> "@Override\r\n" +
                    "public void onSuccess(FileDownloadTask.TaskSnapshot _param1) {\r\n" +
                    "final long _totalByteCount = _param1.getTotalByteCount();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDeleteSuccess" -> "@Override\r\n" +
                    "public void onSuccess(Object _param1) {\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onFailure" -> "@Override\r\n" +
                    "public void onFailure(Exception _param1) {\r\n" +
                    "final String _message = _param1.getMessage();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onResponse" -> "@Override\r\n" +
                    "public void onResponse(String _param1, String _param2, HashMap<String, Object> _param3) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final String _response = _param2;\r\n" +
                    "final HashMap<String, Object> _responseHeaders = _param3;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onErrorResponse" -> "@Override\r\n" +
                    "public void onErrorResponse(String _param1, String _param2) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final String _message = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onSpeechResult" -> "@Override\r\n" +
                    "public void onResults(Bundle _param1) {\r\n" +
                    "final ArrayList<String> _results = _param1.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);\r\n" +
                    "final String _result = _results.get(0);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onSpeechError" -> "@Override\r\n" +
                    "public void onError(int _param1) {\r\n" +
                    "final String _errorMessage;\r\n" +
                    "switch (_param1) {\r\n" +
                    "case SpeechRecognizer.ERROR_AUDIO:\r\n" +
                    "_errorMessage = \"audio error\";\r\n" +
                    "break;\r\n" +
                    "\r\n" +
                    "case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:\r\n" +
                    "_errorMessage = \"speech timeout\";\r\n" +
                    "break;\r\n" +
                    "\r\n" +
                    "case SpeechRecognizer.ERROR_NO_MATCH:\r\n" +
                    "_errorMessage = \"speech no match\";\r\n" +
                    "break;\r\n" +
                    "\r\n" +
                    "case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:\r\n" +
                    "_errorMessage = \"recognizer busy\";\r\n" +
                    "break;\r\n" +
                    "\r\n" +
                    "case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:\r\n" +
                    "_errorMessage = \"recognizer insufficient permissions\";\r\n" +
                    "break;\r\n" +
                    "\r\n" +
                    "default:\r\n" +
                    "_errorMessage = \"recognizer other error\";\r\n" +
                    "break;\r\n" +
                    "}\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onConnected" -> "@Override\r\n" +
                    "public void onConnected(String _param1, HashMap<String, Object> _param2) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final HashMap<String, Object> _deviceData = _param2;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDataReceived" -> "@Override\r\n" +
                    "public void onDataReceived(String _param1, byte[] _param2, int _param3) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final String _data = new String(_param2, 0, _param3);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onDataSent" -> "@Override\r\n" +
                    "public void onDataSent(String _param1, byte[] _param2) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final String _data = new String(_param2);\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onConnectionError" -> "@Override\r\n" +
                    "public void onConnectionError(String _param1, String _param2, String _param3) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    "final String _connectionState = _param2;\r\n" +
                    "final String _errorMessage = _param3;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onConnectionStopped" -> "@Override\r\n" +
                    "public void onConnectionStopped(String _param1) {\r\n" +
                    "final String _tag = _param1;\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            case "onMapReady" -> eventLogic;
            case "onMarkerClicked" -> "@Override\r\n" +
                    "public boolean onMarkerClick(Marker _param1) {\r\n" +
                    "final String _id = _param1.getTag().toString();\r\n" +
                    eventLogic + "\r\n" +
                    "return false;\r\n" +
                    "}";
            case "onLocationChanged" -> "@Override\r\n" +
                    "public void onLocationChanged(Location _param1) {\r\n" +
                    "final double _lat = _param1.getLatitude();\r\n" +
                    "final double _lng = _param1.getLongitude();\r\n" +
                    "final double _acc = _param1.getAccuracy();\r\n" +
                    eventLogic + "\r\n" +
                    "}";
            default -> ManageEvent.f(targetId, eventName, eventLogic);
        };
    }

    /**
     * @return One or more lines which declare a Type's necessary fields.
     * Example for a Camera Component:
     * <pre>
     * private File _file_&lt;component name&gt;;
     * </pre>
     */
    public static String a(String typeName, String typeInstanceName, AccessModifier accessModifier, String... parameters) {
        return a(typeName, typeInstanceName, accessModifier, false, parameters);
    }

    public static String a(String typeName, String typeInstanceName, AccessModifier accessModifier, boolean isViewBindingEnabled, String... parameters) {
        String fieldDeclaration = "";

        if (typeName.equals("include") || typeName.equals("#")) {
            fieldDeclaration = "";
        } else {
            if (!isViewBindingEnabled) {
                fieldDeclaration = accessModifier.getName();
                String initializer = getInitializer(typeName, parameters);
                String builtInType = mq.e(typeName);
                if (initializer.isEmpty()) {
                    if (!(builtInType.isEmpty() || builtInType.equals("RewardedVideoAd") || builtInType.equals("FirebaseCloudMessage") || builtInType.equals("FragmentStatePagerAdapter"))) {
                        fieldDeclaration += " " + builtInType + " " + typeInstanceName + ";";
                    } else {
                        switch (typeName) {
                            case "FirebaseCloudMessage":
                                fieldDeclaration = "";
                                break;
                            case "FragmentStatePagerAdapter":
                                fieldDeclaration += " " + a(typeInstanceName + "Fragment", false) + " " + typeInstanceName + ";";
                                break;
                            case "RewardedVideoAd":
                                fieldDeclaration += " RewardedAd " + typeInstanceName + ";";
                                break;
                            default:
                                fieldDeclaration += " " + typeName + " " + typeInstanceName + ";";
                                break;
                        }
                    }
                } else {
                    String typeNameOfField = builtInType;

                    if (builtInType.isEmpty() && "Videos".equals(typeName)) {
                        typeNameOfField = "Intent";
                    }

                    fieldDeclaration += " " + typeNameOfField + " " + typeInstanceName + " = " + initializer + ";";
                }
            }

            switch (typeName) {
                case "FirebaseDB":
                    fieldDeclaration += "\r\nprivate ChildEventListener _" + typeInstanceName + "_child_listener;";
                    break;

                case "Gyroscope":
                    fieldDeclaration += "\r\nprivate SensorEventListener _" + typeInstanceName + "_sensor_listener;";
                    break;

                case "FirebaseAuth":
                    fieldDeclaration += "\r\nprivate OnCompleteListener<AuthResult> _" + typeInstanceName + "_create_user_listener;\r\n" +
                            "private OnCompleteListener<AuthResult> _" + typeInstanceName + "_sign_in_listener;\r\n" +
                            "private OnCompleteListener<Void> _" + typeInstanceName + "_reset_password_listener;\r\n" +
                            // Fields/Events added by Agus
                            "private OnCompleteListener<Void> " + typeInstanceName + "_updateEmailListener;\r\n" +
                            "private OnCompleteListener<Void> " + typeInstanceName + "_updatePasswordListener;\r\n" +
                            "private OnCompleteListener<Void> " + typeInstanceName + "_emailVerificationSentListener;\r\n" +
                            "private OnCompleteListener<Void> " + typeInstanceName + "_deleteUserListener;\r\n" +
                            "private OnCompleteListener<Void> " + typeInstanceName + "_updateProfileListener;\r\n" +
                            "private OnCompleteListener<AuthResult> " + typeInstanceName + "_phoneAuthListener;\r\n" +
                            "private OnCompleteListener<AuthResult> " + typeInstanceName + "_googleSignInListener;\r\n";
                    break;

                case "InterstitialAd":
                    fieldDeclaration += "\r\nprivate InterstitialAdLoadCallback _" + typeInstanceName + "_interstitial_ad_load_callback;";
                    fieldDeclaration += "\r\nprivate FullScreenContentCallback _" + typeInstanceName + "_full_screen_content_callback;";
                    break;

                case "RewardedVideoAd":
                    fieldDeclaration += "\r\nprivate OnUserEarnedRewardListener _" + typeInstanceName + "_on_user_earned_reward_listener;";
                    fieldDeclaration += "\r\nprivate RewardedAdLoadCallback _" + typeInstanceName + "_rewarded_ad_load_callback;";
                    fieldDeclaration += "\r\nprivate FullScreenContentCallback _" + typeInstanceName + "_full_screen_content_callback;";
                    break;

                case "FirebaseStorage":
                    fieldDeclaration += "\r\nprivate OnCompleteListener<Uri> _" + typeInstanceName + "_upload_success_listener;\r\n" +
                            "private OnSuccessListener<FileDownloadTask.TaskSnapshot> _" + typeInstanceName + "_download_success_listener;\r\n" +
                            "private OnSuccessListener _" + typeInstanceName + "_delete_success_listener;\r\n" +
                            "private OnProgressListener _" + typeInstanceName + "_upload_progress_listener;\r\n" +
                            "private OnProgressListener _" + typeInstanceName + "_download_progress_listener;\r\n" +
                            "private OnFailureListener _" + typeInstanceName + "_failure_listener;\r\n";
                    break;

                case "Camera":
                    fieldDeclaration += "\r\nprivate File _file_" + typeInstanceName + ";";
                    break;

                case "RequestNetwork":
                    fieldDeclaration += "\r\nprivate RequestNetwork.RequestListener _" + typeInstanceName + "_request_listener;";
                    break;

                case "BluetoothConnect":
                    fieldDeclaration += "\r\nprivate BluetoothConnect.BluetoothConnectionListener _" + typeInstanceName + "_bluetooth_connection_listener;";
                    break;

                case "LocationManager":
                    fieldDeclaration += "\r\nprivate LocationListener _" + typeInstanceName + "_location_listener;";
                    break;

                case "MapView":
                    fieldDeclaration += "\r\nprivate GoogleMapController _" + typeInstanceName + "_controller;";
                    break;

                case "Videos":
                    fieldDeclaration += "\r\nprivate File file_" + typeInstanceName + ";";
                    break;

                case "PhoneAuthProvider.OnVerificationStateChangedCallbacks":
                    fieldDeclaration += "private PhoneAuthProvider.ForceResendingToken " + typeInstanceName + "_resendToken;";
                    break;

                case "TimePickerDialog":
                    fieldDeclaration += "\r\nprivate TimePickerDialog.OnTimeSetListener " + typeInstanceName + "_listener;";
                    break;

                default:
                    fieldDeclaration = ComponentsHandler.extraVar(typeName, fieldDeclaration, typeInstanceName);
                    break;
            }
        }

        return fieldDeclaration.trim();
    }

    /**
     * @return Code of a More Block
     */
    public static String getMoreBlockCode(String moreBlockName, String moreBlockSpec, String moreBlockLogic) {
        String code = "public " + ReturnMoreblockManager.getMbTypeCode(moreBlockName) + " _" +
                ReturnMoreblockManager.getMbName(moreBlockName) + "(";
        ArrayList<String> parameterSpecs = FB.c(moreBlockSpec);
        boolean isFirstParameter = true;

        for (String parameterSpec : parameterSpecs) {
            // Avoid label spec parts
            if (parameterSpec.charAt(0) == '%') {
                char parameterType = parameterSpec.charAt(1);
                switch (parameterType) {
                    case 'b':
                        String str = code;
                        if (!isFirstParameter) {
                            str += ", ";
                        }

                        code = str + "final boolean _" + parameterSpec.substring(3);
                        break;

                    case 'd':
                        str = code;
                        if (!isFirstParameter) {
                            str += ", ";
                        }

                        code = str + "final double _" + parameterSpec.substring(3);
                        break;

                    case 's':
                        str = code;
                        if (!isFirstParameter) {
                            str += ", ";
                        }

                        code = str + "final String _" + parameterSpec.substring(3);
                        break;

                    default:
                        if (parameterType == 'm') {
                            str = code;
                            if (!isFirstParameter) {
                                str += ", ";
                            }

                            int lastIndexOfPeriod = parameterSpec.lastIndexOf(".");
                            code = str +
                                    "final " + mq.e(mq.b(parameterSpec.substring(3, lastIndexOfPeriod))) + " _" +
                                    parameterSpec.substring(lastIndexOfPeriod + 1);
                            break;
                        } else {
                            continue;
                        }
                }

                isFirstParameter = false;
            }
        }

        return code + ") {\r\n" +
                moreBlockLogic + "\r\n" +
                "}\r\n";
    }

    /**
     * @return Code of an adapter for a ListView
     */
    public static String getListAdapterCode(Ox ox, String widgetName, String itemResourceName, ArrayList<ViewBean> views, String onBindCustomViewLogic, boolean isViewBindingEnabled) {
        String className = a(widgetName, isViewBindingEnabled);

        String initializers = "";
        StringBuilder initializersBuilder = new StringBuilder(initializers);
        for (ViewBean bean : views) {
            Set<String> toNotAdd = ox.readAttributesToReplace(bean);
            if (!toNotAdd.contains("android:id")) {
                initializersBuilder.append(getViewInitializerString(bean)).append("\r\n");
            }
        }
        initializers = initializersBuilder.toString();

        String baseCode = "public class " + className + " extends BaseAdapter {\r\n" +
                "\r\n" +
                "ArrayList<HashMap<String, Object>> _data;\r\n" +
                "\r\n" +
                "public " + className + "(ArrayList<HashMap<String, Object>> _arr) {\r\n" +
                "_data = _arr;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public int getCount() {\r\n" +
                "return _data.size();\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public HashMap<String, Object> getItem(int _index) {\r\n" +
                "return _data.get(_index);\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public long getItemId(int _index) {\r\n" +
                "return _index;\r\n" +
                "}\r\n" +
                "\r\n";
        if (isViewBindingEnabled) {
            String bindingName = ViewBindingBuilder.generateFileNameForLayout(itemResourceName);
            baseCode += "@Override\r\n" +
                    "public View getView(final int _position, View _v, ViewGroup _container) {\r\n" +
                    bindingName + " binding = " + bindingName + ".inflate(getLayoutInflater());\r\n" +
                    "View _view = binding.getRoot();\r\n";
        } else {
            baseCode += "@Override\r\n" +
                    "public View getView(final int _position, View _v, ViewGroup _container) {\r\n" +
                    "LayoutInflater _inflater = getLayoutInflater();\r\n" +
                    "View _view = _v;\r\n" +
                    "if (_view == null) {\r\n" +
                    "_view = _inflater.inflate(R.layout." + itemResourceName + ", null);\r\n" +
                    "}\r\n";

            if (!TextUtils.isEmpty(initializers)) {
                baseCode += "\r\n" +
                        initializers;
            }
        }

        if (!TextUtils.isEmpty(onBindCustomViewLogic.trim())) {
            baseCode += "\r\n" +
                    onBindCustomViewLogic + "\r\n";
        }

        return baseCode + "\r\n" +
                "return _view;\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * @return An initializer for that component/variable.
     * Example initializer for an Intent component: <code>new Intent()</code>
     * Example initializer for a boolean variable: <code>false</code>
     */
    public static String getInitializer(String name, String... parameters) {
        switch (name) {
            case "boolean":
                return "false";

            case "double":
                return "0";

            case "String":
                return "\"\"";

            case "Map":
                return "new HashMap<>()";

            case "ListInt":
            case "ListString":
            case "ListMap":
                return "new ArrayList<>()";

            case "Intent":
                return "new Intent()";

            case "Calendar":
                return "Calendar.getInstance()";

            case "FirebaseDB":
                String reference = "";
                if (parameters[0] != null && !parameters[0].isEmpty()) {
                    reference = parameters[0].replace(";", "");
                }
                return "_firebase.getReference(\"" + reference + "\")";

            case "ObjectAnimator":
                return "new ObjectAnimator()";

            case "FirebaseStorage":
                reference = "";
                if (parameters[0] != null && !parameters[0].isEmpty()) {
                    reference = parameters[0].replace(";", "");
                }
                return "_firebase_storage.getReference(\"" + reference + "\")";

            case "Camera":
                return "new Intent(MediaStore.ACTION_IMAGE_CAPTURE)";

            case "FilePicker":
                return "new Intent(Intent.ACTION_GET_CONTENT)";

            default:
                return "";
        }
    }

    /**
     * @return Content of a generated <code>BluetoothConnect.java</code> file, without indentation
     */
    public static String b(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import android.app.Activity;\r\n" +
                "import android.bluetooth.BluetoothAdapter;\r\n" +
                "import android.bluetooth.BluetoothDevice;\r\n" +
                "import android.content.Intent;\r\n" +
                "\r\n" +
                "import java.util.ArrayList;\r\n" +
                "import java.util.HashMap;\r\n" +
                "import java.util.Set;\r\n" +
                "import java.util.UUID;\r\n" +
                "\r\n" +
                "public class BluetoothConnect {\r\n" +
                "private static final String DEFAULT_UUID = \"00001101-0000-1000-8000-00805F9B34FB\";\r\n" +
                "\r\n" +
                "private Activity activity;\r\n" +
                "\r\n" +
                "private BluetoothAdapter bluetoothAdapter;\r\n" +
                "\r\n" +
                "public BluetoothConnect(Activity activity) {\r\n" +
                "this.activity = activity;\r\n" +
                "this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();\r\n" +
                "}\r\n" +
                "\r\n" +
                "public boolean isBluetoothEnabled() {\r\n" +
                "if (bluetoothAdapter != null) return true;\r\n" +
                "\r\n" +
                "return false;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public boolean isBluetoothActivated() {\r\n" +
                "if (bluetoothAdapter == null) return false;\r\n" +
                "\r\n" +
                "return bluetoothAdapter.isEnabled();\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void activateBluetooth() {\r\n" +
                "Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);\r\n" +
                "activity.startActivity(intent);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public String getRandomUUID() {\r\n" +
                "return String.valueOf(UUID.randomUUID());\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void getPairedDevices(ArrayList<HashMap<String, Object>> results) {\r\n" +
                "Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();\r\n" +
                "\r\n" +
                "if (pairedDevices.size() > 0) {\r\n" +
                "for (BluetoothDevice device : pairedDevices) {\r\n" +
                "HashMap<String, Object> result = new HashMap<>();\r\n" +
                "result.put(\"name\", device.getName());\r\n" +
                "result.put(\"address\", device.getAddress());\r\n" +
                "\r\n" +
                "results.add(result);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void readyConnection(BluetoothConnectionListener listener, String tag) {\r\n" +
                "if (BluetoothController.getInstance().getState().equals(BluetoothController.STATE_NONE)) {\r\n" +
                "BluetoothController.getInstance().start(this, listener, tag, UUID.fromString(DEFAULT_UUID), bluetoothAdapter);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void readyConnection(BluetoothConnectionListener listener, String uuid, String tag) {\r\n" +
                "if (BluetoothController.getInstance().getState().equals(BluetoothController.STATE_NONE)) {\r\n" +
                "BluetoothController.getInstance().start(this, listener, tag, UUID.fromString(uuid), bluetoothAdapter);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "\r\n" +
                "public void startConnection(BluetoothConnectionListener listener, String address, String tag) {\r\n" +
                "BluetoothDevice device = bluetoothAdapter.getRemoteDevice(address);\r\n" +
                "\r\n" +
                "BluetoothController.getInstance().connect(device, this, listener, tag, UUID.fromString(DEFAULT_UUID), bluetoothAdapter);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void startConnection(BluetoothConnectionListener listener, String uuid, String address, String tag) {\r\n" +
                "BluetoothDevice device = bluetoothAdapter.getRemoteDevice(address);\r\n" +
                "\r\n" +
                "BluetoothController.getInstance().connect(device, this, listener, tag, UUID.fromString(uuid), bluetoothAdapter);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void stopConnection(BluetoothConnectionListener listener, String tag) {\r\n" +
                "BluetoothController.getInstance().stop(this, listener, tag);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void sendData(BluetoothConnectionListener listener, String data, String tag) {\r\n" +
                "String state = BluetoothController.getInstance().getState();\r\n" +
                "\r\n" +
                "if (!state.equals(BluetoothController.STATE_CONNECTED)) {\r\n" +
                "listener.onConnectionError(tag, state, \"Bluetooth is not connected yet\");\r\n" +
                "return;\r\n" +
                "}\r\n" +
                "\r\n" +
                "BluetoothController.getInstance().write(data.getBytes());\r\n" +
                "}\r\n" +
                "\r\n" +
                "public Activity getActivity() {\r\n" +
                "return activity;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public interface BluetoothConnectionListener {\r\n" +
                "void onConnected(String tag, HashMap<String, Object> deviceData);\r\n" +
                "void onDataReceived(String tag, byte[] data, int bytes);\r\n" +
                "void onDataSent(String tag, byte[] data);\r\n" +
                "void onConnectionError(String tag, String connectionState, String message);\r\n" +
                "void onConnectionStopped(String tag);\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    public static String getDefaultActivityLifecycleCode(String eventName, String viewType, String viewId) {
        boolean isMapView = viewType.equals("MapView");
        boolean isAdView = viewType.equals("AdView");
        StringBuilder code = new StringBuilder();

        switch (eventName) {
            case "onBackPressed":
                if (viewType.equals("DrawerLayout")) {
                    code.append("if (").append(viewId).append(".isDrawerOpen(GravityCompat.START)) {\r\n");
                    code.append(viewId).append(".closeDrawer(GravityCompat.START);").append("\r\n");
                    code.append("} else {\r\n");
                    code.append("super.onBackPressed();").append("\r\n");
                    code.append("}");
                }
                break;

            case "onDestroy":
                if (isMapView) {
                    code.append(viewId).append(".onDestroy();");
                }
                if (isAdView) {
                    code.append("if (").append(viewId).append(" != null) {\r\n");
                    code.append(viewId).append(".destroy();\r\n");
                    code.append("}");
                }
                break;

            case "onPause":
                if (isMapView) {
                    code.append(viewId).append(".onPause();");
                }
                if (isAdView) {
                    code.append("if (").append(viewId).append(" != null) {\r\n");
                    code.append(viewId).append(".pause();\r\n");
                    code.append("}");
                }
                break;

            case "onStart":
                if (isMapView) {
                    code.append(viewId).append(".onStart();");
                }
                break;

            case "onResume":
                if (isMapView) {
                    code.append(viewId).append(".onResume();");
                }
                if (isAdView) {
                    code.append("if (").append(viewId).append(" != null) {\r\n");
                    code.append(viewId).append(".resume();\r\n");
                    code.append("}");
                }
                break;

            case "onStop":
                if (isMapView) {
                    code.append(viewId).append(".onStop();");
                }
                break;
        }
        return code.toString();
    }

    public static String getBindingOrViewName(String name, boolean isViewBinding) {
        if (isViewBinding) {
            return "binding." + ViewBindingBuilder.generateParameterFromId(name);
        } else {
            return name;
        }
    }

    /**
     * @return Initializer of a View to be added to _initialize(Bundle)
     */
    public static String getViewInitializer(String type, String name, boolean isInFragment, boolean viewBinding) {
        String initializer = "";

        if (!type.equals("include") && !type.equals("#")) {
            if (!viewBinding) {
                initializer = name + " = " +
                        (isInFragment ? "_view.findViewById(R.id." : "findViewById(R.id.") +
                        name + ");";
            }
        }

        return switch (type) {
            case "WebView" -> initializer + "\r\n" +
                    getBindingOrViewName(name, viewBinding) + ".getSettings().setJavaScriptEnabled(true);\r\n" +
                    getBindingOrViewName(name, viewBinding) + ".getSettings().setSupportZoom(true);";
            case "MapView" -> initializer + "\r\n" +
                    getBindingOrViewName(name, viewBinding) + ".onCreate(_savedInstanceState);\r\n";
            case "VideoView" -> {
                String mediaControllerName = name + "_controller";
                yield initializer + "\r\n" +
                        "MediaController " + mediaControllerName + " = new MediaController(this);\r\n" +
                        getBindingOrViewName(name, viewBinding) + ".setMediaController(" + mediaControllerName + ");";
            }
            default -> initializer;
        };
    }

    /**
     * @return Initializer for a Component that'd appear in <code>_initialize(Bundle)</code>
     */
    public static String getComponentInitializerCode(String componentNameId, String
            componentName, String... parameters) {
        switch (componentNameId) {
            case "SharedPreferences":
                String preferenceFilename = "";
                if (parameters[0] != null && !parameters[0].isEmpty()) {
                    preferenceFilename = parameters[0].replace(";", "");
                }
                return componentName + " = getSharedPreferences(\"" + preferenceFilename + "\", Activity.MODE_PRIVATE);";

            case "Vibrator":
                return componentName + " = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);";

            case "Dialog":
                return componentName + " = new AlertDialog.Builder(this);";

            case "Gyroscope":
                return componentName + " = (SensorManager) getSystemService(Context.SENSOR_SERVICE);\r\n" +
                        "if (" + componentName + ".getDefaultSensor(Sensor.TYPE_GYROSCOPE) == null) {\r\n" +
                        "SketchwareUtil.showMessage(getApplicationContext(), \"Gyroscope is not supported on this device\");\r\n" +
                        "}";

            case "FirebaseAuth":
                return componentName + " = FirebaseAuth.getInstance();";

            case "FilePicker":
                String mimeType;
                if (parameters[0] != null && !parameters[0].isEmpty()) {
                    mimeType = parameters[0].replace(";", "");
                } else {
                    mimeType = "*/*";
                }
                return componentName + ".setType(\"" + mimeType + "\");\r\n" +
                        componentName + ".putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);";

            case "Camera":
                return "_file_" + componentName + " = FileUtil.createNewPictureFile(getApplicationContext());\r\n" +
                        "Uri _uri_" + componentName + ";\r\n" +
                        "if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {\r\n" +
                        "_uri_" + componentName + " = FileProvider.getUriForFile(getApplicationContext(), getApplicationContext().getPackageName() + \".provider\", _file_" + componentName + ");\r\n" +
                        "} else {\r\n" +
                        "_uri_" + componentName + " = Uri.fromFile(_file_" + componentName + ");\r\n" +
                        "}\r\n" +
                        componentName + ".putExtra(MediaStore.EXTRA_OUTPUT, _uri_" + componentName + ");\r\n" +
                        componentName + ".addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);";

            case "RequestNetwork":
                return componentName + " = new RequestNetwork(this);";

            case "TextToSpeech":
                return componentName + " = new TextToSpeech(getApplicationContext(), null);";

            case "SpeechToText":
                return componentName + " = SpeechRecognizer.createSpeechRecognizer(this);";

            case "BluetoothConnect":
                return componentName + " = new BluetoothConnect(this);";

            case "LocationManager":
                return componentName + " = (LocationManager) getSystemService(Context.LOCATION_SERVICE);";

            case "TimePickerDialog":
                return componentName + " = new TimePickerDialog(this, " + componentName + "_listener, Calendar.HOUR_OF_DAY, Calendar.MINUTE, false);";

            case "FragmentStatePagerAdapter":
                return componentName + " = new " + a(componentName + "Fragment", false) + "(getApplicationContext(), getSupportFragmentManager());";

            case "Videos":
                return "file_" + componentName + " = FileUtil.createNewPictureFile(getApplicationContext());\r\n"
                        + "Uri _uri_" + componentName + " = null;\r\n"
                        + "if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {\r\n"
                        + "_uri_" + componentName + " = FileProvider.getUriForFile(getApplicationContext(), " +
                        "getApplicationContext().getPackageName() + \".provider\", file_" + componentName + ");\r\n"
                        + "}\r\n"
                        + "else {\r\n"
                        + "_uri_" + componentName + " = Uri.fromFile(file_" + componentName + ");\r\n"
                        + "}\r\n"
                        + componentName + ".putExtra(MediaStore.EXTRA_OUTPUT, _uri_" + componentName + ");\r\n"
                        + componentName + ".addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);";

            case "DatePickerDialog":
                return componentName + " = new DatePickerDialog(this);";

            default:
                return ComponentsHandler.defineExtraVar(componentNameId, componentName);

        }
    }

    /**
     * @return Content of a generated <code>BluetoothController.java</code> file, without indentation
     */
    public static String c(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import android.bluetooth.BluetoothAdapter;\r\n" +
                "import android.bluetooth.BluetoothDevice;\r\n" +
                "import android.bluetooth.BluetoothServerSocket;\r\n" +
                "import android.bluetooth.BluetoothSocket;\r\n" +
                "\r\n" +
                "import java.io.InputStream;\r\n" +
                "import java.io.OutputStream;\r\n" +
                "import java.util.HashMap;\r\n" +
                "import java.util.UUID;\r\n" +
                "\r\n" +
                "public class BluetoothController {\r\n" +
                "public static final String STATE_NONE = \"none\";\r\n" +
                "public static final String STATE_LISTEN = \"listen\";\r\n" +
                "public static final String STATE_CONNECTING = \"connecting\";\r\n" +
                "public static final String STATE_CONNECTED = \"connected\";\r\n" +
                "\r\n" +
                "private AcceptThread acceptThread;\r\n" +
                "private ConnectThread connectThread;\r\n" +
                "private ConnectedThread connectedThread;\r\n" +
                "\r\n" +
                "private String state = STATE_NONE;\r\n" +
                "\r\n" +
                "private static BluetoothController instance;\r\n" +
                "\r\n" +
                "public static synchronized BluetoothController getInstance() {\r\n" +
                "if (instance == null) {\r\n" +
                "instance = new BluetoothController();\r\n" +
                "}\r\n" +
                "\r\n" +
                "return instance;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public synchronized void start(BluetoothConnect bluetoothConnect, BluetoothConnect.BluetoothConnectionListener listener, String tag, UUID uuid, BluetoothAdapter bluetoothAdapter) {\r\n" +
                "if (connectThread != null) {\r\n" +
                "connectThread.cancel();\r\n" +
                "connectThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (connectedThread != null) {\r\n" +
                "connectedThread.cancel();\r\n" +
                "connectedThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (acceptThread != null) {\r\n" +
                "acceptThread.cancel();\r\n" +
                "acceptThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "acceptThread = new AcceptThread(bluetoothConnect, listener, tag, uuid, bluetoothAdapter);\r\n" +
                "acceptThread.start();}\r\n" +
                "\r\n" +
                "public synchronized void connect(BluetoothDevice device, BluetoothConnect bluetoothConnect, BluetoothConnect.BluetoothConnectionListener listener, String tag, UUID uuid, BluetoothAdapter bluetoothAdapter) {\r\n" +
                "if (state.equals(STATE_CONNECTING)) {\r\n" +
                "if (connectThread != null) {\r\n" +
                "connectThread.cancel();\r\n" +
                "connectThread = null;\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (connectedThread != null) {\r\n" +
                "connectedThread.cancel();\r\n" +
                "connectedThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "connectThread = new ConnectThread(device, bluetoothConnect, listener, tag, uuid, bluetoothAdapter);\r\n" +
                "connectThread.start();\r\n" +
                "}\r\n" +
                "\r\n" +
                "public synchronized void connected(BluetoothSocket socket, final BluetoothDevice device, BluetoothConnect bluetoothConnect, final BluetoothConnect.BluetoothConnectionListener listener, final String tag) {\r\n" +
                "if (connectThread != null) {\r\n" +
                "connectThread.cancel();\r\n" +
                "connectThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (connectedThread != null) {\r\n" +
                "connectedThread.cancel();\r\n" +
                "connectedThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (acceptThread != null) {\r\n" +
                "acceptThread.cancel();\r\n" +
                "acceptThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "connectedThread = new ConnectedThread(socket, bluetoothConnect, listener, tag);\r\n" +
                "connectedThread.start();\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "HashMap<String, Object> deviceMap = new HashMap<>();\r\n" +
                "deviceMap.put(\"name\", device.getName());\r\n" +
                "deviceMap.put(\"address\", device.getAddress());\r\n" +
                "\r\n" +
                "listener.onConnected(tag, deviceMap);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "\r\n" +
                "public synchronized void stop(BluetoothConnect bluetoothConnect, final BluetoothConnect.BluetoothConnectionListener listener, final String tag) {\r\n" +
                "if (connectThread != null) {\r\n" +
                "connectThread.cancel();\r\n" +
                "connectThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (connectedThread != null) {\r\n" +
                "connectedThread.cancel();\r\n" +
                "connectedThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (acceptThread != null) {\r\n" +
                "acceptThread.cancel();\r\n" +
                "acceptThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "state = STATE_NONE;\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "listener.onConnectionStopped(tag);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void write(byte[] out) {\r\n" +
                "ConnectedThread r;\r\n" +
                "\r\n" +
                "synchronized (this) {\r\n" +
                "if (!state.equals(STATE_CONNECTED)) return;\r\n" +
                "r = connectedThread;\r\n" +
                "}\r\n" +
                "\r\n" +
                "r.write(out);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void connectionFailed(BluetoothConnect bluetoothConnect, final BluetoothConnect.BluetoothConnectionListener listener, final String tag, final String message) {\r\n" +
                "state = STATE_NONE;\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "listener.onConnectionError(tag, state, message);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void connectionLost(BluetoothConnect bluetoothConnect, final BluetoothConnect.BluetoothConnectionListener listener, final String tag) {\r\n" +
                "state = STATE_NONE;\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "listener.onConnectionError(tag, state, \"Bluetooth connection is disconnected\");\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "\r\n" +
                "public String getState() {\r\n" +
                "return state;\r\n" +
                "}\r\n" +
                "\r\n" +
                "private class AcceptThread extends Thread {\r\n" +
                "private BluetoothServerSocket serverSocket;\r\n" +
                "\r\n" +
                "private BluetoothConnect bluetoothConnect;\r\n" +
                "private BluetoothConnect.BluetoothConnectionListener listener;\r\n" +
                "private String tag;\r\n" +
                "\r\n" +
                "public AcceptThread(BluetoothConnect bluetoothConnect, BluetoothConnect.BluetoothConnectionListener listener, String tag, UUID uuid, BluetoothAdapter bluetoothAdapter) {\r\n" +
                "this.bluetoothConnect = bluetoothConnect;\r\n" +
                "this.listener = listener;\r\n" +
                "this.tag = tag;\r\n" +
                "\r\n" +
                "try {\r\n" +
                "serverSocket = bluetoothAdapter.listenUsingRfcommWithServiceRecord(tag, uuid);\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "\r\n" +
                "state = STATE_LISTEN;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "BluetoothSocket bluetoothSocket;\r\n" +
                "\r\n" +
                "while (!state.equals(STATE_CONNECTED)) {\r\n" +
                "try {\r\n" +
                "bluetoothSocket = serverSocket.accept();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "break;\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (bluetoothSocket != null) {\r\n" +
                "synchronized (BluetoothController.this) {\r\n" +
                "switch (state) {\r\n" +
                "case STATE_LISTEN:\r\n" +
                "case STATE_CONNECTING:\r\n" +
                "connected(bluetoothSocket, bluetoothSocket.getRemoteDevice(), bluetoothConnect, listener, tag);\r\n" +
                "break;\r\n" +
                "case STATE_NONE:\r\n" +
                "case STATE_CONNECTED:\r\n" +
                "try {\r\n" +
                "bluetoothSocket.close();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "break;\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void cancel() {\r\n" +
                "try {\r\n" +
                "serverSocket.close();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "private class ConnectThread extends Thread {\r\n" +
                "private BluetoothDevice device;\r\n" +
                "private BluetoothSocket socket;\r\n" +
                "\r\n" +
                "private BluetoothConnect bluetoothConnect;\r\n" +
                "private BluetoothConnect.BluetoothConnectionListener listener;\r\n" +
                "private String tag;\r\n" +
                "private BluetoothAdapter bluetoothAdapter;\r\n" +
                "\r\n" +
                "public ConnectThread(BluetoothDevice device, BluetoothConnect bluetoothConnect, BluetoothConnect.BluetoothConnectionListener listener, String tag, UUID uuid, BluetoothAdapter bluetoothAdapter) {\r\n" +
                "this.device = device;\r\n" +
                "this.bluetoothConnect = bluetoothConnect;\r\n" +
                "this.listener = listener;\r\n" +
                "this.tag = tag;\r\n" +
                "this.bluetoothAdapter = bluetoothAdapter;\r\n" +
                "\r\n" +
                "try {\r\n" +
                "socket = device.createRfcommSocketToServiceRecord(uuid);\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "\r\n" +
                "state = STATE_CONNECTING;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "bluetoothAdapter.cancelDiscovery();\r\n" +
                "\r\n" +
                "try {\r\n" +
                "socket.connect();\r\n" +
                "} catch (Exception e) {\r\n" +
                "try {\r\n" +
                "socket.close();\r\n" +
                "} catch (Exception e2) {\r\n" +
                "e2.printStackTrace();\r\n" +
                "}\r\n" +
                "connectionFailed(bluetoothConnect, listener, tag, e.getMessage());\r\n" +
                "return;\r\n" +
                "}\r\n" +
                "\r\n" +
                "synchronized (BluetoothController.this) {\r\n" +
                "connectThread = null;\r\n" +
                "}\r\n" +
                "\r\n" +
                "connected(socket, device, bluetoothConnect, listener, tag);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void cancel() {\r\n" +
                "try {\r\n" +
                "socket.close();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "private class ConnectedThread extends Thread {\r\n" +
                "private BluetoothSocket socket;\r\n" +
                "private InputStream inputStream;\r\n" +
                "private OutputStream outputStream;\r\n" +
                "\r\n" +
                "private BluetoothConnect bluetoothConnect;\r\n" +
                "private BluetoothConnect.BluetoothConnectionListener listener;\r\n" +
                "private String tag;\r\n" +
                "\r\n" +
                "public ConnectedThread(BluetoothSocket socket, BluetoothConnect bluetoothConnect, BluetoothConnect.BluetoothConnectionListener listener, String tag) {\r\n" +
                "this.bluetoothConnect = bluetoothConnect;\r\n" +
                "this.listener = listener;\r\n" +
                "this.tag = tag;\r\n" +
                "\r\n" +
                "this.socket = socket;\r\n" +
                "\r\n" +
                "try {\r\n" +
                "inputStream = socket.getInputStream();\r\n" +
                "outputStream = socket.getOutputStream();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "\r\n" +
                "state = STATE_CONNECTED;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void run() {\r\n" +
                "while (state.equals(STATE_CONNECTED)) {\r\n" +
                "try {\r\n" +
                "final byte[] buffer = new byte[1024];\r\n" +
                "final int bytes = inputStream.read(buffer);\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "listener.onDataReceived(tag, buffer, bytes);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "connectionLost(bluetoothConnect, listener, tag);\r\n" +
                "break;\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void write(final byte[] buffer) {\r\n" +
                "try {\r\n" +
                "outputStream.write(buffer);\r\n" +
                "\r\n" +
                "bluetoothConnect.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "listener.onDataSent(tag, buffer);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void cancel() {\r\n" +
                "try {\r\n" +
                "socket.close();\r\n" +
                "} catch (Exception e) {\r\n" +
                "e.printStackTrace();\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * @return A generated top-level <code>build.gradle</code> file, with indentation
     */
    public static String c(String androidGradlePluginVersion, String
            googleMobileServicesVersion) {
        return "// Top-level build file where you can add configuration options common to all sub-projects/modules.\r\n" +
                "buildscript {\r\n" +
                "    repositories {\r\n" +
                "        google()\r\n" +
                "        mavenCentral()\r\n" +
                "    }\r\n" +
                "    dependencies {\r\n" +
                "        classpath 'com.android.tools.build:gradle:" + androidGradlePluginVersion + "'\r\n" +
                "        classpath 'com.google.gms:google-services:" + googleMobileServicesVersion + "'\r\n" +
                "        // NOTE: Do not place your application dependencies here; they belong\r\n" +
                "        // in the individual module build.gradle files\r\n" +
                "    }\r\n" +
                "}\r\n" +
                "\r\n" +
                "allprojects {\r\n" +
                "    repositories {\r\n" +
                "        google()\r\n" +
                "        mavenCentral()\r\n" +
                "    }\r\n" +
                "}\r\n" +
                "\r\n" +
                "tasks.register(\"clean\", Delete) {\r\n" +
                "    delete rootProject.buildDir\r\n" +
                "}\r\n";
    }

    /**
     * @return A single line to initialize a drawer view.
     */
    public static String getDrawerViewInitializer(String type, String viewName, String
            viewContainerName) {
        String initializer = "";
        if (!type.equals("include") && !type.equals("#")) {
            initializer = "_drawer_" + viewName + " = " + viewContainerName + ".findViewById(R.id." + viewName + ");";
        }

        return initializer;
    }

    /**
     * @return Line declaring a field required for <code>componentName</code>
     */
    public static String getComponentFieldCode(String componentName) {
        return switch (componentName) {
            case "FirebaseDB" ->
                    "private FirebaseDatabase _firebase = FirebaseDatabase.getInstance();";
            case "Timer" -> "private Timer _timer = new Timer();";
            case "FirebaseStorage" ->
                    "private FirebaseStorage _firebase_storage = FirebaseStorage.getInstance();";
            case "InterstitialAd" -> "private String _ad_unit_id;";
            case "RewardedVideoAd" -> "private String _reward_ad_unit_id;";
            default -> "";
        };
    }

    public static String getListenerCode(String eventName, String componentName, String
            eventLogic) {
        return switch (eventName) {
            case "onClickListener" ->
                    componentName + ".setOnClickListener(new View.OnClickListener() {\r\n" +
                            eventLogic + "\r\n" +
                            "});";
            case "sensorEventListener" -> {
                String sensorEventListenerName = "_" + componentName + "_sensor_listener";
                yield sensorEventListenerName + " = new SensorEventListener() {\r\n"
                        + eventLogic + "\r\n"
                        + "};\r\n"
                        + componentName + ".registerListener(" + sensorEventListenerName + ", " + componentName
                        + ".getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_NORMAL);";
            }
            case "onTextChangedListener" ->
                    componentName + ".addTextChangedListener(new TextWatcher() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onDeleteSuccessListener" ->
                    "_" + componentName + "_delete_success_listener = new OnSuccessListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onDownloadSuccessListener" ->
                    "_" + componentName + "_download_success_listener = new OnSuccessListener<FileDownloadTask.TaskSnapshot>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "recognitionListener" ->
                    componentName + ".setRecognitionListener(new RecognitionListener() {\r\n"
                            + "@Override\r\n"
                            + "public void onReadyForSpeech(Bundle _param1) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onBeginningOfSpeech() {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onRmsChanged(float _param1) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onBufferReceived(byte[] _param1) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onEndOfSpeech() {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onPartialResults(Bundle _param1) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onEvent(int _param1, Bundle _param2) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onFailureListener" ->
                    "_" + componentName + "_failure_listener = new OnFailureListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onDownloadProgressListener" ->
                    "_" + componentName + "_download_progress_listener = new OnProgressListener<FileDownloadTask.TaskSnapshot>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onMapMarkerClickListener" ->
                    "_" + componentName.replace("binding.", "") + "_controller.setOnMarkerClickListener(new GoogleMap.OnMarkerClickListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "authCreateUserComplete" ->
                    "_" + componentName + "_create_user_listener = new OnCompleteListener<AuthResult>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "webViewClient" -> componentName + ".setWebViewClient(new WebViewClient() {\r\n"
                    + eventLogic + "\r\n"
                    + "});";
            case "requestListener" ->
                    "_" + componentName + "_request_listener = new RequestNetwork.RequestListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onItemSelectedListener" ->
                    componentName + ".setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onMapReadyCallback" -> {
                String googleMapControllerName = "_" + componentName.replace("binding.", "") + "_controller";
                yield googleMapControllerName + " = new GoogleMapController(" + componentName + ", new OnMapReadyCallback() {\r\n"
                        + "@Override\r\n"
                        + "public void onMapReady(GoogleMap _googleMap) {\r\n"
                        + googleMapControllerName + ".setGoogleMap(_googleMap);\r\n"
                        + eventLogic + "\r\n"
                        + "}\r\n"
                        + "});";
            }
            case "animatorListener" ->
                    componentName + ".addListener(new Animator.AnimatorListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onItemClickListener" ->
                    componentName + ".setOnItemClickListener(new AdapterView.OnItemClickListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "authSignInUserComplete" ->
                    "_" + componentName + "_sign_in_listener = new OnCompleteListener<AuthResult>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onSeekBarChangeListener" ->
                    componentName + ".setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onItemLongClickListener" ->
                    componentName + ".setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onUploadSuccessListener" ->
                    "_" + componentName + "_upload_success_listener = new OnCompleteListener<Uri>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onDateChangeListener" ->
                    componentName + ".setOnDateChangeListener(new CalendarView.OnDateChangeListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "bluetoothConnectionListener" ->
                    "_" + componentName + "_bluetooth_connection_listener = new BluetoothConnect.BluetoothConnectionListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "locationListener" ->
                    "_" + componentName + "_location_listener = new LocationListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onStatusChanged(String provider, int status, Bundle extras) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onProviderEnabled(String provider) {\r\n"
                            + "}\r\n"
                            + "\r\n"
                            + "@Override\r\n"
                            + "public void onProviderDisabled(String provider) {\r\n"
                            + "}\r\n"
                            + "};";
            case "authResetEmailSent" ->
                    "_" + componentName + "_reset_password_listener = new OnCompleteListener<Void>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "onCheckChangedListener" ->
                    componentName + ".setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {\r\n"
                            + eventLogic + "\r\n"
                            + "});";
            case "onUploadProgressListener" ->
                    "_" + componentName + "_upload_progress_listener = new OnProgressListener<UploadTask.TaskSnapshot>() {\r\n"
                            + eventLogic + "\r\n"
                            + "};";
            case "childEventListener" -> {
                String childEventListenerName = "_" + componentName + "_child_listener";
                yield childEventListenerName + " = new ChildEventListener() {\r\n"
                        + eventLogic + "\r\n" +
                        "};\r\n"
                        + componentName + ".addChildEventListener(" + childEventListenerName + ");";
            }
            default -> ManageEvent.g(eventName, componentName, eventLogic);
        };
    }

    /**
     * @return Content of a generated <code>FileUtil.java</code> file, with indentation
     */
    public static String e(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import android.content.ContentResolver;\r\n" +
                "import android.content.ContentUris;\r\n" +
                "import android.content.Context;\r\n" +
                "import android.database.Cursor;\r\n" +
                "import android.graphics.Bitmap;\r\n" +
                "import android.graphics.BitmapFactory;\r\n" +
                "import android.graphics.Canvas;\r\n" +
                "import android.graphics.ColorFilter;\r\n" +
                "import android.graphics.ColorMatrix;\r\n" +
                "import android.graphics.ColorMatrixColorFilter;\r\n" +
                "import android.graphics.LightingColorFilter;\r\n" +
                "import android.graphics.Matrix;\r\n" +
                "import android.graphics.Paint;\r\n" +
                "import android.graphics.PorterDuff;\r\n" +
                "import android.graphics.PorterDuffXfermode;\r\n" +
                "import android.graphics.Rect;\r\n" +
                "import android.graphics.RectF;\r\n" +
                "import android.media.ExifInterface;\r\n" +
                "import android.net.Uri;\r\n" +
                "import android.os.Build;\r\n" +
                "import android.os.Environment;\r\n" +
                "import android.provider.DocumentsContract;\r\n" +
                "import android.provider.MediaStore;\r\n" +
                "import android.text.TextUtils;\r\n" +
                "\r\n" +
                "import java.io.File;\r\n" +
                "import java.io.FileInputStream;\r\n" +
                "import java.io.FileOutputStream;\r\n" +
                "import java.io.FileReader;\r\n" +
                "import java.io.FileWriter;\r\n" +
                "import java.io.IOException;\r\n" +
                "import java.net.URLDecoder;\r\n" +
                "import java.text.SimpleDateFormat;\r\n" +
                "import java.util.ArrayList;\r\n" +
                "import java.util.Date;\r\n" +
                "\r\n" +
                "public class FileUtil {\r\n" +
                "\r\n" +
                "    private static void createNewFile(String path) {\r\n" +
                "        int lastSep = path.lastIndexOf(File.separator);\r\n" +
                "        if (lastSep > 0) {\r\n" +
                "            String dirPath = path.substring(0, lastSep);\r\n" +
                "            makeDir(dirPath);\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        File file = new File(path);\r\n" +
                "\r\n" +
                "        try {\r\n" +
                "            if (!file.exists()) file.createNewFile();\r\n" +
                "        } catch (IOException e) {\r\n" +
                "            e.printStackTrace();\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static String readFile(String path) {\r\n" +
                "        createNewFile(path);\r\n" +
                "\r\n" +
                "        StringBuilder sb = new StringBuilder();\r\n" +
                "        FileReader fr = null;\r\n" +
                "        try {\r\n" +
                "            fr = new FileReader(new File(path));\r\n" +
                "\r\n" +
                "            char[] buff = new char[1024];\r\n" +
                "            int length = 0;\r\n" +
                "\r\n" +
                "            while ((length = fr.read(buff)) > 0) {\r\n" +
                "                sb.append(new String(buff, 0, length));\r\n" +
                "            }\r\n" +
                "        } catch (IOException e) {\r\n" +
                "            e.printStackTrace();\r\n" +
                "        } finally {\r\n" +
                "            if (fr != null) {\r\n" +
                "                try {\r\n" +
                "                    fr.close();\r\n" +
                "                } catch (Exception e) {\r\n" +
                "                    e.printStackTrace();\r\n" +
                "                }\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        return sb.toString();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void writeFile(String path, String str) {\r\n" +
                "        createNewFile(path);\r\n" +
                "        FileWriter fileWriter = null;\r\n" +
                "\r\n" +
                "        try {\r\n" +
                "            fileWriter = new FileWriter(new File(path), false);\r\n" +
                "            fileWriter.write(str);\r\n" +
                "            fileWriter.flush();\r\n" +
                "        } catch (IOException e) {\r\n" +
                "            e.printStackTrace();\r\n" +
                "        } finally {\r\n" +
                "            try {\r\n" +
                "                if (fileWriter != null)\r\n" +
                "                    fileWriter.close();\r\n" +
                "            } catch (IOException e) {\r\n" +
                "                e.printStackTrace();\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void copyFile(String sourcePath, String destPath) {\r\n" +
                "        if (!isExistFile(sourcePath)) return;\r\n" +
                "        createNewFile(destPath);\r\n" +
                "\r\n" +
                "        FileInputStream fis = null;\r\n" +
                "        FileOutputStream fos = null;\r\n" +
                "\r\n" +
                "        try {\r\n" +
                "            fis = new FileInputStream(sourcePath);\r\n" +
                "            fos = new FileOutputStream(destPath, false);\r\n" +
                "\r\n" +
                "            byte[] buff = new byte[1024];\r\n" +
                "            int length = 0;\r\n" +
                "\r\n" +
                "            while ((length = fis.read(buff)) > 0) {\r\n" +
                "                fos.write(buff, 0, length);\r\n" +
                "            }\r\n" +
                "        } catch (IOException e) {\r\n" +
                "            e.printStackTrace();\r\n" +
                "        } finally {\r\n" +
                "            if (fis != null) {\r\n" +
                "                try {\r\n" +
                "                    fis.close();\r\n" +
                "                } catch (IOException e) {\r\n" +
                "                    e.printStackTrace();\r\n" +
                "                }\r\n" +
                "            }\r\n" +
                "            if (fos != null) {\r\n" +
                "                try {\r\n" +
                "                    fos.close();\r\n" +
                "                } catch (IOException e) {\r\n" +
                "                    e.printStackTrace();\r\n" +
                "                }\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void copyDir(String oldPath, String newPath) {\r\n" +
                "        File oldFile = new File(oldPath);\r\n" +
                "        File[] files = oldFile.listFiles();\r\n" +
                "        File newFile = new File(newPath);\r\n" +
                "        if (!newFile.exists()) {\r\n" +
                "            newFile.mkdirs();\r\n" +
                "        }\r\n" +
                "        for (File file : files) {\r\n" +
                "            if (file.isFile()) {\r\n" +
                "                copyFile(file.getPath(), newPath + \"/\" + file.getName());\r\n" +
                "            } else if (file.isDirectory()) {\r\n" +
                "                copyDir(file.getPath(), newPath + \"/\" + file.getName());\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void moveFile(String sourcePath, String destPath) {\r\n" +
                "        copyFile(sourcePath, destPath);\r\n" +
                "        deleteFile(sourcePath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void deleteFile(String path) {\r\n" +
                "        File file = new File(path);\r\n" +
                "\r\n" +
                "        if (!file.exists()) return;\r\n" +
                "\r\n" +
                "        if (file.isFile()) {\r\n" +
                "            file.delete();\r\n" +
                "            return;\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        File[] fileArr = file.listFiles();\r\n" +
                "\r\n" +
                "        if (fileArr != null) {\r\n" +
                "            for (File subFile : fileArr) {\r\n" +
                "                if (subFile.isDirectory()) {\r\n" +
                "                    deleteFile(subFile.getAbsolutePath());\r\n" +
                "                }\r\n" +
                "\r\n" +
                "                if (subFile.isFile()) {\r\n" +
                "                    subFile.delete();\r\n" +
                "                }\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        file.delete();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static boolean isExistFile(String path) {\r\n" +
                "        File file = new File(path);\r\n" +
                "        return file.exists();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void makeDir(String path) {\r\n" +
                "        if (!isExistFile(path)) {\r\n" +
                "            File file = new File(path);\r\n" +
                "            file.mkdirs();\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void listDir(String path, ArrayList<String> list) {\r\n" +
                "        File dir = new File(path);\r\n" +
                "        if (!dir.exists() || dir.isFile()) return;\r\n" +
                "\r\n" +
                "        File[] listFiles = dir.listFiles();\r\n" +
                "        if (listFiles == null || listFiles.length <= 0) return;\r\n" +
                "\r\n" +
                "        if (list == null) return;\r\n" +
                "        list.clear();\r\n" +
                "        for (File file : listFiles) {\r\n" +
                "            list.add(file.getAbsolutePath());\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static boolean isDirectory(String path) {\r\n" +
                "        if (!isExistFile(path)) return false;\r\n" +
                "        return new File(path).isDirectory();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static boolean isFile(String path) {\r\n" +
                "        if (!isExistFile(path)) return false;\r\n" +
                "        return new File(path).isFile();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static long getFileLength(String path) {\r\n" +
                "        if (!isExistFile(path)) return 0;\r\n" +
                "        return new File(path).length();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static String getExternalStorageDir() {\r\n" +
                "        return Environment.getExternalStorageDirectory().getAbsolutePath();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static String getPackageDataDir(Context context) {\r\n" +
                "        return context.getExternalFilesDir(null).getAbsolutePath();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static String getPublicDir(String type) {\r\n" +
                "        return Environment.getExternalStoragePublicDirectory(type).getAbsolutePath();\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static String convertUriToFilePath(final Context context, final Uri uri) {\r\n" +
                "        String path = null;\r\n" +
                "        if (DocumentsContract.isDocumentUri(context, uri)) {\r\n" +
                "            if (isExternalStorageDocument(uri)) {\r\n" +
                "                final String docId = DocumentsContract.getDocumentId(uri);\r\n" +
                "                final String[] split = docId.split(\":\");\r\n" +
                "                final String type = split[0];\r\n" +
                "\r\n" +
                "                if (\"primary\".equalsIgnoreCase(type)) {\r\n" +
                "                    path = Environment.getExternalStorageDirectory() + \"/\" + split[1];\r\n" +
                "                }\r\n" +
                "            } else if (isDownloadsDocument(uri)) {\r\n" +
                "                final String docId = DocumentsContract.getDocumentId(uri);\r\n" +
                "                final String[] split = docId.split(\":\");\r\n" +
                "                final String type = split[0];\r\n" +
                "\r\n" +
                "                if (\"raw\".equalsIgnoreCase(type)) {\r\n" +
                "                    return split[1];\r\n" +
                //referenced from: https://github.com/Javernaut/WhatTheCodec/issues/2
                "                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && \"msf\".equalsIgnoreCase(type)) {\r\n" +
                "                    final String selection = \"_id=?\";\r\n" +
                "                    final String[] selectionArgs = new String[]{\r\n" +
                "                            split[1]\r\n" +
                "                    };\r\n" +
                "\r\n" +
                "                    path = getDataColumn(context, MediaStore.Downloads.EXTERNAL_CONTENT_URI, selection, selectionArgs);\r\n" +
                "                } else {\r\n" +
                "\r\n" +
                "                    final Uri contentUri = ContentUris\r\n" +
                "                            .withAppendedId(Uri.parse(\"content://downloads/public_downloads\"), Long.valueOf(docId));\r\n" +
                "\r\n" +
                "                    path = getDataColumn(context, contentUri, null, null);\r\n" +
                "                }\r\n" +
                "            } else if (isMediaDocument(uri)) {\r\n" +
                "                final String docId = DocumentsContract.getDocumentId(uri);\r\n" +
                "                final String[] split = docId.split(\":\");\r\n" +
                "                final String type = split[0];\r\n" +
                "\r\n" +
                "                Uri contentUri = null;\r\n" +
                "                if (\"image\".equals(type)) {\r\n" +
                "                    contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;\r\n" +
                "                } else if (\"video\".equals(type)) {\r\n" +
                "                    contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;\r\n" +
                "                } else if (\"audio\".equals(type)) {\r\n" +
                "                    contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;\r\n" +
                "                }\r\n" +
                "\r\n" +
                "                final String selection = \"_id=?\";\r\n" +
                "                final String[] selectionArgs = new String[]{\r\n" +
                "                        split[1]\r\n" +
                "                };\r\n" +
                "\r\n" +
                "                path = getDataColumn(context, contentUri, selection, selectionArgs);\r\n" +
                "            }\r\n" +
                "        } else if (ContentResolver.SCHEME_CONTENT.equalsIgnoreCase(uri.getScheme())) {\r\n" +
                "            path = getDataColumn(context, uri, null, null);\r\n" +
                "        } else if (ContentResolver.SCHEME_FILE.equalsIgnoreCase(uri.getScheme())) {\r\n" +
                "            path = uri.getPath();\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        if (path != null) {\r\n" +
                "            try {\r\n" +
                "                return URLDecoder.decode(path, \"UTF-8\");\r\n" +
                "            } catch(Exception e) {\r\n" +
                "                return null;\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "        return null;\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    private static String getDataColumn(Context context, Uri uri, String selection, String[] selectionArgs) {\r\n" +
                "        final String column = MediaStore.Images.Media.DATA;\r\n" +
                "        final String[] projection = {\r\n" +
                "                column\r\n" +
                "        };\r\n" +
                "\r\n" +
                "        try (Cursor cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs, null)) {\r\n" +
                "            if (cursor != null && cursor.moveToFirst()) {\r\n" +
                "                final int column_index = cursor.getColumnIndexOrThrow(column);\r\n" +
                "                return cursor.getString(column_index);\r\n" +
                "            }\r\n" +
                "        } catch (Exception e) {\r\n" +
                "\r\n" +
                "        }\r\n" +
                "        return null;\r\n" +
                "    }\r\n" +
                "\r\n" +
                "\r\n" +
                "    private static boolean isExternalStorageDocument(Uri uri) {\r\n" +
                "        return \"com.android.externalstorage.documents\".equals(uri.getAuthority());\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    private static boolean isDownloadsDocument(Uri uri) {\r\n" +
                "        return \"com.android.providers.downloads.documents\".equals(uri.getAuthority());\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    private static boolean isMediaDocument(Uri uri) {\r\n" +
                "        return \"com.android.providers.media.documents\".equals(uri.getAuthority());\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    private static void saveBitmap(Bitmap bitmap, String destPath) {\r\n" +
                "        FileUtil.createNewFile(destPath);\r\n" +
                "        try (FileOutputStream out = new FileOutputStream(new File(destPath))) {\r\n" +
                "            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);\r\n" +
                "        } catch (Exception e) {\r\n" +
                "            e.printStackTrace();\r\n" +
                "        }\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static Bitmap getScaledBitmap(String path, int max) {\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(path);\r\n" +
                "\r\n" +
                "        int width = src.getWidth();\r\n" +
                "        int height = src.getHeight();\r\n" +
                "        float rate = 0.0f;\r\n" +
                "\r\n" +
                "        if (width > height) {\r\n" +
                "            rate = max / (float) width;\r\n" +
                "            height = (int) (height * rate);\r\n" +
                "            width = max;\r\n" +
                "        } else {\r\n" +
                "            rate = max / (float) height;\r\n" +
                "            width = (int) (width * rate);\r\n" +
                "            height = max;\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        return Bitmap.createScaledBitmap(src, width, height, true);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {\r\n" +
                "        final int width = options.outWidth;\r\n" +
                "        final int height = options.outHeight;\r\n" +
                "        int inSampleSize = 1;\r\n" +
                "\r\n" +
                "        if (height > reqHeight || width > reqWidth) {\r\n" +
                "            final int halfHeight = height / 2;\r\n" +
                "            final int halfWidth = width / 2;\r\n" +
                "\r\n" +
                "            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {\r\n" +
                "                inSampleSize *= 2;\r\n" +
                "            }\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        return inSampleSize;\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static Bitmap decodeSampleBitmapFromPath(String path, int reqWidth, int reqHeight) {\r\n" +
                "        final BitmapFactory.Options options = new BitmapFactory.Options();\r\n" +
                "        options.inJustDecodeBounds = true;\r\n" +
                "        BitmapFactory.decodeFile(path, options);\r\n" +
                "\r\n" +
                "        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);\r\n" +
                "\r\n" +
                "        options.inJustDecodeBounds = false;\r\n" +
                "        return BitmapFactory.decodeFile(path, options);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void resizeBitmapFileRetainRatio(String fromPath, String destPath, int max) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap bitmap = getScaledBitmap(fromPath, max);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void resizeBitmapFileToSquare(String fromPath, String destPath, int max) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Bitmap bitmap = Bitmap.createScaledBitmap(src, max, max, true);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void resizeBitmapFileToCircle(String fromPath, String destPath) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src.getWidth(),\r\n" +
                "                src.getHeight(), Bitmap.Config.ARGB_8888);\r\n" +
                "        Canvas canvas = new Canvas(bitmap);\r\n" +
                "\r\n" +
                "        final int color = 0xff424242;\r\n" +
                "        final Paint paint = new Paint();\r\n" +
                "        final Rect rect = new Rect(0, 0, src.getWidth(), src.getHeight());\r\n" +
                "\r\n" +
                "        paint.setAntiAlias(true);\r\n" +
                "        canvas.drawARGB(0, 0, 0, 0);\r\n" +
                "        paint.setColor(color);\r\n" +
                "        canvas.drawCircle(src.getWidth() / 2, src.getHeight() / 2,\r\n" +
                "                src.getWidth() / 2, paint);\r\n" +
                "        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));\r\n" +
                "        canvas.drawBitmap(src, rect, rect, paint);\r\n" +
                "\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void resizeBitmapFileWithRoundedBorder(String fromPath, String destPath, int pixels) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src.getWidth(), src\r\n" +
                "                .getHeight(), Bitmap.Config.ARGB_8888);\r\n" +
                "        Canvas canvas = new Canvas(bitmap);\r\n" +
                "\r\n" +
                "        final int color = 0xff424242;\r\n" +
                "        final Paint paint = new Paint();\r\n" +
                "        final Rect rect = new Rect(0, 0, src.getWidth(), src.getHeight());\r\n" +
                "        final RectF rectF = new RectF(rect);\r\n" +
                "        final float roundPx = pixels;\r\n" +
                "\r\n" +
                "        paint.setAntiAlias(true);\r\n" +
                "        canvas.drawARGB(0, 0, 0, 0);\r\n" +
                "        paint.setColor(color);\r\n" +
                "        canvas.drawRoundRect(rectF, roundPx, roundPx, paint);\r\n" +
                "\r\n" +
                "        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));\r\n" +
                "        canvas.drawBitmap(src, rect, rect, paint);\r\n" +
                "\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void cropBitmapFileFromCenter(String fromPath, String destPath, int w, int h) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "\r\n" +
                "        int width = src.getWidth();\r\n" +
                "        int height = src.getHeight();\r\n" +
                "\r\n" +
                "        if (width < w && height < h) return;\r\n" +
                "\r\n" +
                "        int x = 0;\r\n" +
                "        int y = 0;\r\n" +
                "\r\n" +
                "        if (width > w) x = (width - w) / 2;\r\n" +
                "\r\n" +
                "        if (height > h) y = (height - h) / 2;\r\n" +
                "\r\n" +
                "        int cw = w;\r\n" +
                "        int ch = h;\r\n" +
                "\r\n" +
                "        if (w > width) cw = width;\r\n" +
                "\r\n" +
                "        if (h > height) ch = height;\r\n" +
                "\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src, x, y, cw, ch);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void rotateBitmapFile(String fromPath, String destPath, float angle) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Matrix matrix = new Matrix();\r\n" +
                "        matrix.postRotate(angle);\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), matrix, true);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void scaleBitmapFile(String fromPath, String destPath, float x, float y) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Matrix matrix = new Matrix();\r\n" +
                "        matrix.postScale(x, y);\r\n" +
                "\r\n" +
                "        int w = src.getWidth();\r\n" +
                "        int h = src.getHeight();\r\n" +
                "\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src, 0, 0, w, h, matrix, true);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void skewBitmapFile(String fromPath, String destPath, float x, float y) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Matrix matrix = new Matrix();\r\n" +
                "        matrix.postSkew(x, y);\r\n" +
                "\r\n" +
                "        int w = src.getWidth();\r\n" +
                "        int h = src.getHeight();\r\n" +
                "\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src, 0, 0, w, h, matrix, true);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void setBitmapFileColorFilter(String fromPath, String destPath, int color) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src, 0, 0,\r\n" +
                "                src.getWidth() - 1, src.getHeight() - 1);\r\n" +
                "        Paint p = new Paint();\r\n" +
                "        ColorFilter filter = new LightingColorFilter(color, 1);\r\n" +
                "        p.setColorFilter(filter);\r\n" +
                "        Canvas canvas = new Canvas(bitmap);\r\n" +
                "        canvas.drawBitmap(bitmap, 0, 0, p);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void setBitmapFileBrightness(String fromPath, String destPath, float brightness) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        ColorMatrix cm = new ColorMatrix(new float[]\r\n" +
                "                {\r\n" +
                "                        1, 0, 0, 0, brightness,\r\n" +
                "                        0, 1, 0, 0, brightness,\r\n" +
                "                        0, 0, 1, 0, brightness,\r\n" +
                "                        0, 0, 0, 1, 0\r\n" +
                "                });\r\n" +
                "\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src.getWidth(), src.getHeight(), src.getConfig());\r\n" +
                "        Canvas canvas = new Canvas(bitmap);\r\n" +
                "        Paint paint = new Paint();\r\n" +
                "        paint.setColorFilter(new ColorMatrixColorFilter(cm));\r\n" +
                "        canvas.drawBitmap(src, 0, 0, paint);\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static void setBitmapFileContrast(String fromPath, String destPath, float contrast) {\r\n" +
                "        if (!isExistFile(fromPath)) return;\r\n" +
                "        Bitmap src = BitmapFactory.decodeFile(fromPath);\r\n" +
                "        ColorMatrix cm = new ColorMatrix(new float[]\r\n" +
                "                {\r\n" +
                "                        contrast, 0, 0, 0, 0,\r\n" +
                "                        0, contrast, 0, 0, 0,\r\n" +
                "                        0, 0, contrast, 0, 0,\r\n" +
                "                        0, 0, 0, 1, 0\r\n" +
                "                });\r\n" +
                "\r\n" +
                "        Bitmap bitmap = Bitmap.createBitmap(src.getWidth(), src.getHeight(), src.getConfig());\r\n" +
                "        Canvas canvas = new Canvas(bitmap);\r\n" +
                "        Paint paint = new Paint();\r\n" +
                "        paint.setColorFilter(new ColorMatrixColorFilter(cm));\r\n" +
                "        canvas.drawBitmap(src, 0, 0, paint);\r\n" +
                "\r\n" +
                "        saveBitmap(bitmap, destPath);\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static int getJpegRotate(String filePath) {\r\n" +
                "        int rotate = 0;\r\n" +
                "        try {\r\n" +
                "            ExifInterface exif = new ExifInterface(filePath);\r\n" +
                "            int iOrientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, -1);\r\n" +
                "\r\n" +
                "            switch (iOrientation) {\r\n" +
                "                case ExifInterface.ORIENTATION_ROTATE_90:\r\n" +
                "                    rotate = 90;\r\n" +
                "                    break;\r\n" +
                "\r\n" +
                "                case ExifInterface.ORIENTATION_ROTATE_180:\r\n" +
                "                    rotate = 180;\r\n" +
                "                    break;\r\n" +
                "\r\n" +
                "                case ExifInterface.ORIENTATION_ROTATE_270:\r\n" +
                "                    rotate = 270;\r\n" +
                "                    break;\r\n" +
                "            }\r\n" +
                "        } catch (IOException e) {\r\n" +
                "            return 0;\r\n" +
                "        }\r\n" +
                "\r\n" +
                "        return rotate;\r\n" +
                "    }\r\n" +
                "\r\n" +
                "    public static File createNewPictureFile(Context context) {\r\n" +
                "        SimpleDateFormat date = new SimpleDateFormat(\"yyyyMMdd_HHmmss\");\r\n" +
                "        String fileName = date.format(new Date()) + \".jpg\";\r\n" +
                "        return new File(context.getExternalFilesDir(Environment.DIRECTORY_DCIM).getAbsolutePath() + File.separator + fileName);\r\n" +
                "    }\r\n" +
                "}\r\n";
    }

    /**
     * @return Content of a <code>GoogleMapController.java</code> file, without indentation
     */
    public static String f(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import com.google.android.gms.maps.CameraUpdateFactory;\r\n" +
                "import com.google.android.gms.maps.GoogleMap;\r\n" +
                "import com.google.android.gms.maps.MapView;\r\n" +
                "import com.google.android.gms.maps.OnMapReadyCallback;\r\n" +
                "import com.google.android.gms.maps.model.BitmapDescriptorFactory;\r\n" +
                "import com.google.android.gms.maps.model.LatLng;\r\n" +
                "import com.google.android.gms.maps.model.Marker;\r\n" +
                "import com.google.android.gms.maps.model.MarkerOptions;\r\n" +
                "\r\n" +
                "import java.util.HashMap;\r\n" +
                "\r\n" +
                "public class GoogleMapController {\r\n" +
                "\r\n" +
                "private GoogleMap googleMap;\r\n" +
                "private MapView mapView;\r\n" +
                "private HashMap<String, Marker> mapMarker;\r\n" +
                "private GoogleMap.OnMarkerClickListener onMarkerClickListener;\r\n" +
                "\r\n" +
                "public GoogleMapController(MapView mapView, OnMapReadyCallback onMapReadyCallback) {\r\n" +
                "this.mapView = mapView;\r\n" +
                "mapMarker = new HashMap<>();\r\n" +
                "\r\n" +
                "this.mapView.getMapAsync(onMapReadyCallback);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setGoogleMap(GoogleMap googleMap) {\r\n" +
                "this.googleMap = googleMap;\r\n" +
                "\r\n" +
                "if (onMarkerClickListener != null) {\r\n" +
                "this.googleMap.setOnMarkerClickListener(onMarkerClickListener);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public GoogleMap getGoogleMap() {\r\n" +
                "return googleMap;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMapType(int _mapType) {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "googleMap.setMapType(_mapType);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setOnMarkerClickListener(GoogleMap.OnMarkerClickListener onMarkerClickListener) {\r\n" +
                "this.onMarkerClickListener = onMarkerClickListener;\r\n" +
                "\r\n" +
                "if (googleMap != null) {\r\n" +
                "this.googleMap.setOnMarkerClickListener(onMarkerClickListener);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void addMarker(String id, double lat, double lng) {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "MarkerOptions markerOptions = new MarkerOptions();\r\n" +
                "markerOptions.position(new LatLng(lat, lng));\r\n" +
                "Marker marker = googleMap.addMarker(markerOptions);\r\n" +
                "marker.setTag(id);\r\n" +
                "mapMarker.put(id, marker);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public Marker getMarker(String id) {\r\n" +
                "return mapMarker.get(id);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMarkerInfo(String id, String title, String snippet) {\r\n" +
                "Marker marker = mapMarker.get(id);\r\n" +
                "if (marker == null) return;\r\n" +
                "\r\n" +
                "marker.setTitle(title);\r\n" +
                "marker.setSnippet(snippet);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMarkerPosition(String id, double lat, double lng) {\r\n" +
                "Marker marker = mapMarker.get(id);\r\n" +
                "if (marker == null) return;\r\n" +
                "\r\n" +
                "marker.setPosition(new LatLng(lat, lng));\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMarkerColor(String id, float color, double alpha) {\r\n" +
                "Marker marker = mapMarker.get(id);\r\n" +
                "if (marker == null) return;\r\n" +
                "\r\n" +
                "marker.setAlpha((float) alpha);\r\n" +
                "marker.setIcon(BitmapDescriptorFactory.defaultMarker(color));\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMarkerIcon(String id, int resIcon) {\r\n" +
                "Marker marker = mapMarker.get(id);\r\n" +
                "if (marker == null) return;\r\n" +
                "\r\n" +
                "marker.setIcon(BitmapDescriptorFactory.fromResource(resIcon));\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setMarkerVisible(String id, boolean visible) {\r\n" +
                "Marker marker = mapMarker.get(id);\r\n" +
                "if (marker == null) return;\r\n" +
                "\r\n" +
                "marker.setVisible(visible);\r\n" +
                "}\r\n" +
                "\r\n" +
                "\r\n" +
                "public void moveCamera(double lat, double lng) {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "googleMap.moveCamera(CameraUpdateFactory.newLatLng(new LatLng(lat, lng)));\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void zoomTo(double zoom) {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "googleMap.moveCamera(CameraUpdateFactory.zoomTo((float) zoom));\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void zoomIn() {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "googleMap.moveCamera(CameraUpdateFactory.zoomIn());\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void zoomOut() {\r\n" +
                "if (googleMap == null) return;\r\n" +
                "\r\n" +
                "googleMap.moveCamera(CameraUpdateFactory.zoomOut());\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * @return Content of a <code>RequestNetworkController.java</code> file, without indentation
     */
    public static String g(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import com.google.gson.Gson;\r\n" +
                "\r\n" +
                "import java.io.IOException;\r\n" +
                "import java.util.HashMap;\r\n" +
                "import java.util.concurrent.TimeUnit;\r\n" +
                "\r\n" +
                "import okhttp3.Call;\r\n" +
                "import okhttp3.Callback;\r\n" +
                "import okhttp3.FormBody;\r\n" +
                "import okhttp3.Headers;\r\n" +
                "import okhttp3.HttpUrl;\r\n" +
                "import okhttp3.MediaType;\r\n" +
                "import okhttp3.OkHttpClient;\r\n" +
                "import okhttp3.Request;\r\n" +
                "import okhttp3.RequestBody;\r\n" +
                "import okhttp3.Response;\r\n" +
                "\r\n" +
                "public class RequestNetworkController {\r\n" +
                "public static final String GET = \"GET\";\r\n" +
                "public static final String POST = \"POST\";\r\n" +
                "public static final String PUT = \"PUT\";\r\n" +
                "public static final String DELETE = \"DELETE\";\r\n" +
                "\r\n" +
                "public static final int REQUEST_PARAM = 0;\r\n" +
                "public static final int REQUEST_BODY = 1;\r\n" +
                "\r\n" +
                "private static final int SOCKET_TIMEOUT = 15000;\r\n" +
                "private static final int READ_TIMEOUT = 25000;\r\n" +
                "\r\n" +
                "protected OkHttpClient client;\r\n" +
                "\r\n" +
                "private static RequestNetworkController mInstance;\r\n" +
                "\r\n" +
                "public static synchronized RequestNetworkController getInstance() {\r\n" +
                "if(mInstance == null) {\r\n" +
                "mInstance = new RequestNetworkController();\r\n" +
                "}\r\n" +
                "return mInstance;\r\n" +
                "}\r\n" +
                "\r\n" +
                "private OkHttpClient getClient() {\r\n" +
                "if (client == null) {\r\n" +
                "OkHttpClient.Builder builder = new OkHttpClient.Builder();\r\n" +
                "builder.connectTimeout(SOCKET_TIMEOUT, TimeUnit.MILLISECONDS);\r\n" +
                "builder.readTimeout(READ_TIMEOUT, TimeUnit.MILLISECONDS);\r\n" +
                "builder.writeTimeout(READ_TIMEOUT, TimeUnit.MILLISECONDS);\r\n" +
                "client = builder.build();\r\n" +
                "}\r\n" +
                "\r\n" +
                "return client;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void execute(final RequestNetwork requestNetwork, String method, String url, final String tag, final RequestNetwork.RequestListener requestListener) {\r\n" +
                "Request.Builder reqBuilder = new Request.Builder();\r\n" +
                "Headers.Builder headerBuilder = new Headers.Builder();\r\n" +
                "\r\n" +
                "if (requestNetwork.getHeaders().size() > 0) {\r\n" +
                "HashMap<String, Object> headers = requestNetwork.getHeaders();\r\n" +
                "\r\n" +
                "for (HashMap.Entry<String, Object> header : headers.entrySet()) {\r\n" +
                "headerBuilder.add(header.getKey(), String.valueOf(header.getValue()));\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "try {\r\n" +
                "if (requestNetwork.getRequestType() == REQUEST_PARAM) {\r\n" +
                "if (method.equals(GET)) {\r\n" +
                "HttpUrl.Builder httpBuilder;\r\n" +
                "\r\n" +
                "try {\r\n" +
                "httpBuilder = HttpUrl.parse(url).newBuilder();\r\n" +
                "} catch (NullPointerException ne) {\r\n" +
                "throw new NullPointerException(\"unexpected url: \" + url);\r\n" +
                "}\r\n" +
                "\r\n" +
                "if (requestNetwork.getParams().size() > 0) {\r\n" +
                "HashMap<String, Object> params = requestNetwork.getParams();\r\n" +
                "\r\n" +
                "for (HashMap.Entry<String, Object> param : params.entrySet()) {\r\n" +
                "httpBuilder.addQueryParameter(param.getKey(), String.valueOf(param.getValue()));\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "reqBuilder.url(httpBuilder.build()).headers(headerBuilder.build()).get();\r\n" +
                "} else {\r\n" +
                "FormBody.Builder formBuilder = new FormBody.Builder();\r\n" +
                "if (requestNetwork.getParams().size() > 0) {\r\n" +
                "HashMap<String, Object> params = requestNetwork.getParams();\r\n" +
                "\r\n" +
                "for (HashMap.Entry<String, Object> param : params.entrySet()) {\r\n" +
                "formBuilder.add(param.getKey(), String.valueOf(param.getValue()));\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "RequestBody reqBody = formBuilder.build();\r\n" +
                "\r\n" +
                "reqBuilder.url(url).headers(headerBuilder.build()).method(method, reqBody);\r\n" +
                "}\r\n" +
                "} else {\r\n" +
                "RequestBody reqBody = RequestBody.create(MediaType.parse(\"application/json\"), new Gson().toJson(requestNetwork.getParams()));\r\n" +
                "\r\n" +
                "if (method.equals(GET)) {\r\n" +
                "reqBuilder.url(url).headers(headerBuilder.build()).get();\r\n" +
                "} else {\r\n" +
                "reqBuilder.url(url).headers(headerBuilder.build()).method(method, reqBody);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "\r\n" +
                "Request req = reqBuilder.build();\r\n" +
                "\r\n" +
                "getClient().newCall(req).enqueue(new Callback() {\r\n" +
                "@Override\r\n" +
                "public void onFailure(Call call, final IOException e) {\r\n" +
                "requestNetwork.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "requestListener.onErrorResponse(tag, e.getMessage());\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public void onResponse(Call call, final Response response) throws IOException {\r\n" +
                "final String responseBody = response.body().string().trim();\r\n" +
                "requestNetwork.getActivity().runOnUiThread(new Runnable() {\r\n" +
                "@Override\r\n" +
                "public void run() {\r\n" +
                "Headers b = response.headers();\r\n" +
                "HashMap<String, Object> map = new HashMap<>();\r\n" +
                "for (String s : b.names()) {\r\n" +
                "map.put(s, b.get(s) != null ? b.get(s) : \"null\");\r\n" +
                "}\r\n" +
                "requestListener.onResponse(tag, responseBody, map);\r\n" +
                "}\r\n" +
                "});\r\n" +
                "}\r\n" +
                "});\r\n" +
                "} catch (Exception e) {\r\n" +
                "requestListener.onErrorResponse(tag, e.getMessage());\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * @return Content of a <code>RequestNetwork.java</code> file, without indentation
     */
    public static String h(String packageName) {
        return "package " + packageName + ";\r\n" +
                "\r\n" +
                "import android.app.Activity;\r\n" +
                "\r\n" +
                "import java.util.HashMap;\r\n" +
                "\r\n" +
                "public class RequestNetwork {\r\n" +
                "private HashMap<String, Object> params = new HashMap<>();\r\n" +
                "private HashMap<String, Object> headers = new HashMap<>();\r\n" +
                "\r\n" +
                "private Activity activity;\r\n" +
                "\r\n" +
                "private int requestType = 0;\r\n" +
                "\r\n" +
                "public RequestNetwork(Activity activity) {\r\n" +
                "this.activity = activity;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setHeaders(HashMap<String, Object> headers) {\r\n" +
                "this.headers = headers;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void setParams(HashMap<String, Object> params, int requestType) {\r\n" +
                "this.params = params;\r\n" +
                "this.requestType = requestType;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public HashMap<String, Object> getParams() {\r\n" +
                "return params;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public HashMap<String, Object> getHeaders() {\r\n" +
                "return headers;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public Activity getActivity() {\r\n" +
                "return activity;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public int getRequestType() {\r\n" +
                "return requestType;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public void startRequestNetwork(String method, String url, String tag, RequestListener requestListener) {\r\n" +
                "RequestNetworkController.getInstance().execute(this, method, url, tag, requestListener);\r\n" +
                "}\r\n" +
                "\r\n" +
                "public interface RequestListener {\r\n" +
                "public void onResponse(String tag, String response, HashMap<String, Object> responseHeaders);\r\n" +
                "public void onErrorResponse(String tag, String message);\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * @return Content of a <code>SketchwareUtil.java</code> file, with indentation
     */
    public static String i(String packageName, boolean isMaterial3Enabled) {
        StringBuilder sketchwareUtilSource = new StringBuilder();

        sketchwareUtilSource.append("package ").append(packageName).append(";");

        sketchwareUtilSource.append("""
                
                import android.app.*;
                import android.content.*;
                import android.graphics.Insets;
                import android.graphics.drawable.*;
                import android.net.*;
                import android.os.Build;
                import android.util.*;
                import android.view.*;
                import android.view.inputmethod.*;
                import android.widget.*;
                
                import java.io.*;
                import java.util.*;
                
                """);

        if (isMaterial3Enabled) {
            sketchwareUtilSource.append("""
                    import com.google.android.material.color.MaterialColors;
                    
                    """);
        }

        sketchwareUtilSource.append("""
                public class SketchwareUtil {
                
                    public static int TOP = 1;
                    public static int CENTER = 2;
                    public static int BOTTOM = 3;
                
                    public static void CustomToast(Context _context, String _message, int _textColor, int _textSize, int _bgColor, int _radius, int _gravity) {
                        Toast _toast = Toast.makeText(_context, _message, Toast.LENGTH_SHORT);
                        View _view = _toast.getView();
                        TextView _textView = _view.findViewById(android.R.id.message);
                        _textView.setTextSize(_textSize);
                        _textView.setTextColor(_textColor);
                        _textView.setGravity(Gravity.CENTER);
                
                        GradientDrawable _gradientDrawable = new GradientDrawable();
                        _gradientDrawable.setColor(_bgColor);
                        _gradientDrawable.setCornerRadius(_radius);
                        _view.setBackground(_gradientDrawable);
                        _view.setPadding(15, 10, 15, 10);
                        _view.setElevation(10);
                
                        switch (_gravity) {
                            case 1:
                                _toast.setGravity(Gravity.TOP, 0, 150);
                                break;
                
                            case 2:
                                _toast.setGravity(Gravity.CENTER, 0, 0);
                                break;
                
                            case 3:
                                _toast.setGravity(Gravity.BOTTOM, 0, 150);
                                break;
                        }
                        _toast.show();
                    }
                
                    public static void CustomToastWithIcon(Context _context, String _message, int _textColor, int _textSize, int _bgColor, int _radius, int _gravity, int _icon) {
                        Toast _toast = Toast.makeText(_context, _message, Toast.LENGTH_SHORT);
                        View _view = _toast.getView();
                        TextView _textView = (TextView) _view.findViewById(android.R.id.message);
                        _textView.setTextSize(_textSize);
                        _textView.setTextColor(_textColor);
                        _textView.setCompoundDrawablesWithIntrinsicBounds(_icon, 0, 0, 0);
                        _textView.setGravity(Gravity.CENTER);
                        _textView.setCompoundDrawablePadding(10);
                
                        GradientDrawable _gradientDrawable = new GradientDrawable();
                        _gradientDrawable.setColor(_bgColor);
                        _gradientDrawable.setCornerRadius(_radius);
                        _view.setBackground(_gradientDrawable);
                        _view.setPadding(10, 10, 10, 10);
                        _view.setElevation(10);
                
                        switch (_gravity) {
                            case 1:
                                _toast.setGravity(Gravity.TOP, 0, 150);
                                break;
                
                            case 2:
                                _toast.setGravity(Gravity.CENTER, 0, 0);
                                break;
                
                            case 3:
                                _toast.setGravity(Gravity.BOTTOM, 0, 150);
                                break;
                        }
                        _toast.show();
                    }
                
                    public static void sortListMap(final ArrayList<HashMap<String, Object>> listMap, final String key, final boolean isNumber, final boolean ascending) {
                        Collections.sort(listMap, new Comparator<HashMap<String, Object>>() {
                            public int compare(HashMap<String, Object> _compareMap1, HashMap<String, Object> _compareMap2) {
                                if (isNumber) {
                                    int _count1 = Integer.valueOf(_compareMap1.get(key).toString());
                                    int _count2 = Integer.valueOf(_compareMap2.get(key).toString());
                                    if (ascending) {
                                        return _count1 < _count2 ? -1 : _count1 < _count2 ? 1 : 0;
                                    } else {
                                        return _count1 > _count2 ? -1 : _count1 > _count2 ? 1 : 0;
                                    }
                                } else {
                                    if (ascending) {
                                        return (_compareMap1.get(key).toString()).compareTo(_compareMap2.get(key).toString());
                                    } else {
                                        return (_compareMap2.get(key).toString()).compareTo(_compareMap1.get(key).toString());
                                    }
                                }
                            }
                        });
                    }
                
                    public static void CropImage(Activity _activity, String _path, int _requestCode) {
                        try {
                            Intent _intent = new Intent("com.android.camera.action.CROP");
                            File _file = new File(_path);
                            Uri _contentUri = Uri.fromFile(_file);
                            _intent.setDataAndType(_contentUri, "image/*");
                            _intent.putExtra("crop", "true");
                            _intent.putExtra("aspectX", 1);
                            _intent.putExtra("aspectY", 1);
                            _intent.putExtra("outputX", 280);
                            _intent.putExtra("outputY", 280);
                            _intent.putExtra("return-data", false);
                            _activity.startActivityForResult(_intent, _requestCode);
                        } catch (ActivityNotFoundException _e) {
                            Toast.makeText(_activity, "Your device doesn't support the crop action!", Toast.LENGTH_SHORT).show();
                        }
                    }
                
                    public static boolean isConnected(Context _context) {
                        ConnectivityManager _connectivityManager = (ConnectivityManager) _context.getSystemService(Context.CONNECTIVITY_SERVICE);
                        NetworkInfo _activeNetworkInfo = _connectivityManager.getActiveNetworkInfo();
                        return _activeNetworkInfo != null && _activeNetworkInfo.isConnected();
                    }
                
                    public static String copyFromInputStream(InputStream _inputStream) {
                        ByteArrayOutputStream _outputStream = new ByteArrayOutputStream();
                        byte[] _buf = new byte[1024];
                        int _i;
                        try {
                            while ((_i = _inputStream.read(_buf)) != -1){
                                _outputStream.write(_buf, 0, _i);
                            }
                            _outputStream.close();
                            _inputStream.close();
                        } catch (IOException _e) {
                        }
                
                        return _outputStream.toString();
                    }
                
                    public static void hideKeyboard(Context _context) {
                        InputMethodManager _inputMethodManager = (InputMethodManager) _context.getSystemService(Context.INPUT_METHOD_SERVICE);
                        _inputMethodManager.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
                    }
                
                    public static void showKeyboard(Context _context) {
                        InputMethodManager _inputMethodManager = (InputMethodManager) _context.getSystemService(Context.INPUT_METHOD_SERVICE);
                        _inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
                    }
                
                    public static void showMessage(Context _context, String _s) {
                        Toast.makeText(_context, _s, Toast.LENGTH_SHORT).show();
                    }
                """);

        if (isMaterial3Enabled) {
            sketchwareUtilSource.append("""
                    
                        public static int getMaterialColor(Context context, int resourceId) {
                            return MaterialColors.getColor(context, resourceId, "getMaterialColor");
                        }
                    
                    """);
        }

        sketchwareUtilSource.append("""
                    public static int getLocationX(View _view) {
                        int _location[] = new int[2];
                        _view.getLocationInWindow(_location);
                        return _location[0];
                    }
                
                    public static int getLocationY(View _view) {
                        int _location[] = new int[2];
                        _view.getLocationInWindow(_location);
                        return _location[1];
                    }
                
                    public static int getRandom(int _min, int _max) {
                        Random random = new Random();
                        return random.nextInt(_max - _min + 1) + _min;
                    }
                
                    public static ArrayList<Double> getCheckedItemPositionsToArray(ListView _list) {
                        ArrayList<Double> _result = new ArrayList<Double>();
                        SparseBooleanArray _arr = _list.getCheckedItemPositions();
                        for (int _iIdx = 0; _iIdx < _arr.size(); _iIdx++) {
                            if (_arr.valueAt(_iIdx))
                                _result.add((double) _arr.keyAt(_iIdx));
                        }
                        return _result;
                    }
                
                    public static float getDip(Context _context, int _input) {
                        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, _input, _context.getResources().getDisplayMetrics());
                    }
                
                    public static int getDisplayWidthPixels(Context _context) {
                        return _context.getResources().getDisplayMetrics().widthPixels;
                    }
                
                    public static int getDisplayHeightPixels(Context _context) {
                        return _context.getResources().getDisplayMetrics().heightPixels;
                    }
                
                    public static void getAllKeysFromMap(Map<String, Object> _map, ArrayList<String> _output) {
                        if (_output == null) return;
                        _output.clear();
                        if (_map == null || _map.size() < 1) return;
                        for (Map.Entry<String, Object> _entry : _map.entrySet()) {
                            _output.add(_entry.getKey());
                        }
                    }
                
                    public static void applyEdgeToEdgeInsets(final Activity _activity, final boolean _hasDrawer, final boolean _hasBottomNavigation, final View _appBar) {
                        if (Build.VERSION.SDK_INT < 35 || _activity == null) return;
                        ViewGroup _content = _activity.findViewById(android.R.id.content);
                        if (_content == null) return;
                        View _insetsRoot = _content.getChildAt(0);
                        if (_insetsRoot == null) return;
                        final View _insetsTarget = _hasDrawer && _insetsRoot instanceof ViewGroup ? ((ViewGroup) _insetsRoot).getChildAt(0) : _insetsRoot;
                        final View _insetsDrawer = _hasDrawer && _insetsRoot instanceof ViewGroup ? ((ViewGroup) _insetsRoot).getChildAt(1) : null;
                        if (_insetsTarget == null) return;
                        final int[] _appliedInsets = {0, 0, 0, 0};
                        final int[] _appliedDrawerInsets = {0, 0};
                        final int[] _appliedAppBarTop = {0};
                        _insetsRoot.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                            @Override
                            public WindowInsets onApplyWindowInsets(View _v, WindowInsets _insets) {
                                Insets _sys = _insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                                int _l = _sys.left;
                                int _t = _appBar != null ? 0 : _sys.top;
                                int _r = _sys.right;
                                int _b;
                                if (_hasBottomNavigation) {
                                    int _imeB = _insets.getInsets(WindowInsets.Type.ime()).bottom;
                                    int _navB = _insets.getInsets(WindowInsets.Type.navigationBars()).bottom;
                                    _b = Math.max(0, _imeB - _navB);
                                } else {
                                    _b = _sys.bottom;
                                }
                                _insetsTarget.setPadding(
                                        _insetsTarget.getPaddingLeft() - _appliedInsets[0] + _l,
                                        _insetsTarget.getPaddingTop() - _appliedInsets[1] + _t,
                                        _insetsTarget.getPaddingRight() - _appliedInsets[2] + _r,
                                        _insetsTarget.getPaddingBottom() - _appliedInsets[3] + _b
                                );
                                _appliedInsets[0] = _l;
                                _appliedInsets[1] = _t;
                                _appliedInsets[2] = _r;
                                _appliedInsets[3] = _b;
                                if (_appBar != null) {
                                    _appBar.setPadding(_appBar.getPaddingLeft(), _appBar.getPaddingTop() - _appliedAppBarTop[0] + _sys.top, _appBar.getPaddingRight(), _appBar.getPaddingBottom());
                                    _appliedAppBarTop[0] = _sys.top;
                                }
                                if (_insetsDrawer != null) {
                                    _insetsDrawer.setPadding(_insetsDrawer.getPaddingLeft(), _insetsDrawer.getPaddingTop() - _appliedDrawerInsets[0] + _sys.top, _insetsDrawer.getPaddingRight(), _insetsDrawer.getPaddingBottom() - _appliedDrawerInsets[1] + _sys.bottom);
                                    _appliedDrawerInsets[0] = _sys.top;
                                    _appliedDrawerInsets[1] = _sys.bottom;
                                }
                                return _insets;
                            }
                        });
                    }
                }
                """);

        return sketchwareUtilSource.toString();
    }

    /**
     * @return Formatted code
     */

    public static String j(String code, boolean indentMultiLineComments) {
        StringBuilder formattedCode = new StringBuilder(4096);
        char[] codeChars = code.toCharArray();
        boolean isXML = isXML(code);
        boolean processingSingleLineComment = false;
        boolean processingMultiLineComment = false;
        boolean processingEscape = false;
        int indentLevel = 0;
        boolean processingChar = false;
        boolean processingString = false;
        boolean isNewLine = true;

        for (int i = 0; i < codeChars.length; i++) {
            char codeBit = codeChars[i];

            if (isNewLine && !processingSingleLineComment && !processingMultiLineComment
                    && !processingChar && !processingString) {
                if (!isXML) {
                    if (codeBit == ' ' || codeBit == '\t') {
                        continue;
                    }
                    if (codeBit == '}') {
                        if (indentLevel > 0) {
                            appendIndent(formattedCode, indentLevel - 1);
                        }
                        formattedCode.append(codeBit);
                        if (indentLevel > 0) {
                            indentLevel -= 1;
                        }
                        if (i + 1 < codeChars.length && codeChars[i + 1] == ';') {
                            formattedCode.append(';');
                            i += 1;
                        }
                        isNewLine = false;
                        continue;
                    }
                    appendIndent(formattedCode, indentLevel);
                }
                isNewLine = false;
            }

            if (processingSingleLineComment) {
                if (codeBit == '\n') {
                    formattedCode.append(codeBit);
                    isNewLine = true;
                    processingSingleLineComment = false;
                } else {
                    formattedCode.append(codeBit);
                }
            } else if (processingMultiLineComment) {
                if (codeBit == '*' && codeChars.length > i + 1 && codeChars[i + 1] == '/') {
                    formattedCode.append(codeBit).append(codeChars[i + 1]);
                    i += 1;
                    processingMultiLineComment = false;
                    continue;
                }
                formattedCode.append(codeBit);
                if (indentMultiLineComments && codeBit == '\n') {
                    isNewLine = true;
                    if (isXML) {
                        appendIndent(formattedCode, indentLevel);
                    }
                }
            } else if (processingEscape) {
                formattedCode.append(codeBit);
                processingEscape = false;
            } else if (codeBit == '\\') {
                formattedCode.append(codeBit);
                processingEscape = true;
            } else if (processingChar) {
                if (codeBit == '\'') {
                    formattedCode.append(codeBit);
                    processingChar = false;
                } else {
                    formattedCode.append(codeBit);
                }
            } else if (processingString) {
                if (codeBit == '"') {
                    formattedCode.append(codeBit);
                    processingString = false;
                } else {
                    formattedCode.append(codeBit);
                }
            } else {
                if (codeBit == '/' && codeChars.length > i + 1) {
                    char nextChar = codeChars[i + 1];
                    if (nextChar == '/') {
                        formattedCode.append(codeBit).append(nextChar);
                        i += 1;
                        processingSingleLineComment = true;
                        continue;
                    }
                    if (nextChar == '*') {
                        formattedCode.append(codeBit).append(nextChar);
                        i += 1;
                        processingMultiLineComment = true;
                        continue;
                    }
                }

                if (isXML) {
                    if (codeBit == '<' && codeChars.length > i + 1) {
                        char nextChar = codeChars[i + 1];
                        if (nextChar == '/') {
                            if (indentLevel > 0) {
                                indentLevel -= 1;
                            }
                            if (isNewLine) {
                                appendIndent(formattedCode, indentLevel);
                            }
                            formattedCode.append(codeBit);
                        } else if (nextChar == '!' || nextChar == '?') {
                            if (isNewLine) {
                                appendIndent(formattedCode, indentLevel);
                            }
                            formattedCode.append(codeBit);
                        } else {
                            if (isNewLine) {
                                appendIndent(formattedCode, indentLevel);
                            }
                            formattedCode.append(codeBit);
                            indentLevel += 1;
                        }
                    } else if (codeBit == '>') {
                        formattedCode.append(codeBit);
                        if (i > 0 && codeChars[i - 1] == '/') {
                            if (indentLevel > 0) {
                                indentLevel -= 1;
                            }
                        }
                    } else if (codeBit == '\n') {
                        formattedCode.append(codeBit);
                        isNewLine = true;
                    } else {
                        if (isNewLine) {
                            appendIndent(formattedCode, indentLevel);
                        }
                        formattedCode.append(codeBit);
                    }
                } else {
                    if (codeBit == '\n') {
                        formattedCode.append(codeBit);
                        isNewLine = true;
                    } else {
                        if (codeBit == '\'') {
                            processingChar = true;
                        }
                        if (codeBit == '"') {
                            processingString = true;
                        }
                        if (codeBit == '{') {
                            indentLevel += 1;
                            formattedCode.append(codeBit);
                            continue;
                        }
                        if (codeBit == '}') {
                            if (indentLevel > 0) {
                                indentLevel -= 1;
                            }
                            formattedCode.append(codeBit);
                            if (i + 1 < codeChars.length && codeChars[i + 1] == ';') {
                                formattedCode.append(';');
                                i += 1;
                            }
                            continue;
                        }
                        formattedCode.append(codeBit);
                    }
                }
            }
        }

        return formattedCode.toString();
    }

    private static boolean isXML(String code) {
        String trimmed = code.trim();
        return trimmed.startsWith("<?xml") || trimmed.startsWith("<") && trimmed.contains(">");
    }

    public static void appendIndent(StringBuilder stringBuilder, int indentSize) {
        for (int i = 0; i < indentSize; ++i) {
            stringBuilder.append('\t');
        }
    }

    public static String pagerAdapter(Ox ox, String pagerName, String
                                              pagerItemLayoutName, ArrayList<ViewBean> pagerItemViews, String onBindCustomViewLogic,
                                      boolean isViewBindingEnabled) {
        String adapterName = a(pagerName, isViewBindingEnabled);

        String viewsInitializer = "";
        StringBuilder viewInitBuilder = new StringBuilder(viewsInitializer);
        for (ViewBean bean : pagerItemViews) {
            Set<String> toNotAdd = ox.readAttributesToReplace(bean);
            if (!toNotAdd.contains("android:id")) {
                viewInitBuilder.append(getViewInitializerString(bean)).append("\r\n");
            }
        }
        viewsInitializer = viewInitBuilder.toString();

        String baseCode = "public class " + adapterName + " extends PagerAdapter {\r\n" +
                "\r\n" +
                "Context _context;\r\n" +
                "ArrayList<HashMap<String, Object>> _data;\r\n" +
                "\r\n" +
                "public " + adapterName + "(Context _ctx, ArrayList<HashMap<String, Object>> _arr) {\r\n" +
                "_context = _ctx;\r\n" +
                "_data = _arr;\r\n" +
                "}\r\n" +
                "\r\n" +
                "public " + adapterName + "(ArrayList<HashMap<String, Object>> _arr) {\r\n" +
                "_context = getApplicationContext();\r\n" +
                "_data = _arr;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public int getCount() {\r\n" +
                "return _data.size();\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public boolean isViewFromObject(View _view, Object _object) {\r\n" +
                "return _view == _object;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public void destroyItem(ViewGroup _container, int _position, Object _object) {\r\n" +
                "_container.removeView((View) _object);\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public int getItemPosition(Object _object) {\r\n" +
                "return super.getItemPosition(_object);\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public CharSequence getPageTitle(int pos) {\r\n" +
                "return onTabLayoutNewTabAdded(pos);\r\n" +
                "}\r\n" +
                "\r\n";
        if (isViewBindingEnabled) {
            String bindingName = ViewBindingBuilder.generateFileNameForLayout(pagerItemLayoutName);
            baseCode += "@Override\r\n" +
                    "public Object instantiateItem(ViewGroup _container, final int _position) {\r\n" +
                    bindingName + " binding = " + bindingName + ".inflate(LayoutInflater.from(_context), _container, false);\r\n";
        } else {
            baseCode += "@Override\r\n" +
                    "public Object instantiateItem(ViewGroup _container,  final int _position) {\r\n" +
                    "View _view = LayoutInflater.from(_context).inflate(R.layout." + pagerItemLayoutName + ", _container, false);\r\n";

            if (!TextUtils.isEmpty(viewsInitializer)) {
                baseCode += "\r\n" +
                        viewsInitializer;
            }
        }

        if (!TextUtils.isEmpty(onBindCustomViewLogic)) {
            baseCode += "\r\n" +
                    onBindCustomViewLogic + "\r\n";
        }

        if (isViewBindingEnabled) {
            baseCode += """
                    View _view = binding.getRoot();\r
                    """;
        }

        return baseCode +
                "\r\n" +
                "_container.addView(_view);\r\n" +
                "return _view;\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    public static String recyclerViewAdapter(Ox ox, String recyclerViewName, String
                                                     itemLayoutName, ArrayList<ViewBean> itemViews, String onBindCustomViewLogic,
                                             boolean isViewBindingEnabled) {
        String adapterName = a(recyclerViewName, isViewBindingEnabled);
        String viewsInitializer = "";
        StringBuilder viewInitBuilder = new StringBuilder(viewsInitializer);
        for (ViewBean bean : itemViews) {
            Set<String> toNotAdd = ox.readAttributesToReplace(bean);
            if (!toNotAdd.contains("android:id")) {
                viewInitBuilder.append(getViewInitializerString(bean)).append("\r\n");
            }
        }
        viewsInitializer = viewInitBuilder.toString();

        String baseCode = "public class " + adapterName + " extends RecyclerView.Adapter<" + adapterName + ".ViewHolder> {\r\n" +
                "\r\n" +
                "ArrayList<HashMap<String, Object>> _data;\r\n" +
                "\r\n" +
                "public " + adapterName + "(ArrayList<HashMap<String, Object>> _arr) {\r\n" +
                "_data = _arr;\r\n" +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {\r\n" +
                "LayoutInflater _inflater = getLayoutInflater();\r\n" +
                "View _v = _inflater.inflate(R.layout." + itemLayoutName + ", null);\r\n" +
                "RecyclerView.LayoutParams _lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);\r\n" +
                "_v.setLayoutParams(_lp);\r\n" +
                "return new ViewHolder(_v);\r\n" +
                "}\r\n" +
                "\r\n";
        if (isViewBindingEnabled) {
            String bindingName = ViewBindingBuilder.generateFileNameForLayout(itemLayoutName);
            baseCode += "@Override\r\n" +
                    "public void onBindViewHolder(ViewHolder _holder, final int _position) {\r\n" +
                    "View _view = _holder.itemView;\r\n" +
                    bindingName + " binding = " + bindingName + ".bind(_view);\r\n";
        } else {
            baseCode += """
                    @Override\r
                    public void onBindViewHolder(ViewHolder _holder, final int _position) {\r
                    View _view = _holder.itemView;\r
                    """;

            if (!TextUtils.isEmpty(viewsInitializer)) {
                baseCode += "\r\n" +
                        viewsInitializer;
            }
        }

        if (!TextUtils.isEmpty(onBindCustomViewLogic)) {
            baseCode += "\r\n" +
                    onBindCustomViewLogic + "\r\n";
        }

        return baseCode +
                "}\r\n" +
                "\r\n" +
                "@Override\r\n" +
                "public int getItemCount() {\r\n" +
                "return _data.size();\r\n" +
                "}\r\n" +
                "\r\n" +
                "public class ViewHolder extends RecyclerView.ViewHolder {\r\n" +
                "public ViewHolder(View v) {\r\n" +
                "super(v);\r\n" +
                "}\r\n" +
                "}\r\n" +
                "}\r\n";
    }

    /**
     * A field's access modifier. Can either be
     * <code>private</code>, <code>protected</code> or <code>public</code>.
     */
    public enum AccessModifier {
        /**
         * MODE_PRIVATE
         */
        PRIVATE("private"),
        /**
         * MODE_PROTECTED
         */
        PROTECTED("protected"),
        /**
         * MODE_PUBLIC
         */
        PUBLIC("public");

        private final String name;

        AccessModifier(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }
}
