package mod.jbk.build;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import a.a.a.Jp;
import a.a.a.KB;
import a.a.a.ProjectBuilder;
import a.a.a.oB;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import pro.sketchware.R;
import pro.sketchware.SketchApplication;

public class BuiltInLibraries {
    public static final File EXTRACTED_COMPILE_ASSETS_PATH = new File(SketchApplication.getContext().getFilesDir(), "libs");
    public static final File EXTRACTED_BUILT_IN_LIBRARIES_PATH = new File(EXTRACTED_COMPILE_ASSETS_PATH, "libs");
    public static final File EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH = new File(EXTRACTED_COMPILE_ASSETS_PATH, "dexs");

    private static final String RELEASES_API_URL =
            "https://api.github.com/repos/Sketchware-Pro/LibraryUpdates/releases";
    private static final String VERSION_MARKER_NAME = ".libs_version";

    /**
     * None final so that field values won't be optimized into code, and to allow easy changing of library names due to that
     */

    public static String ANDROIDX_ACTIVITY = "activity-1.13.0";
    public static String ANDROIDX_ACTIVITY_KTX = "activity-ktx-1.13.0";
    public static String ANDROIDX_ADS_ADSERVICES = "ads-adservices-1.0.0-beta05";
    public static String ANDROIDX_ADS_ADSERVICES_JAVA = "ads-adservices-java-1.0.0-beta05";
    public static String ANDROIDX_ANNOTATION_EXPERIMENTAL = "annotation-experimental-1.4.1";
    public static String ANDROIDX_ANNOTATION_JVM = "annotation-jvm-1.11.0";
    public static String ANDROIDX_APPCOMPAT = "appcompat-1.8.0";
    public static String ANDROIDX_APPCOMPAT_RESOURCES = "appcompat-resources-1.8.0";
    public static String ANDROIDX_ASYNCLAYOUTINFLATER = "asynclayoutinflater-1.0.0";
    public static String ANDROIDX_BROWSER = "browser-1.8.0";
    public static String ANDROIDX_CARDVIEW = "cardview-1.0.0";
    public static String ANDROIDX_COLLECTION_JVM = "collection-jvm-1.6.0";
    public static String ANDROIDX_CONCURRENT_FUTURES = "concurrent-futures-1.1.0";
    public static String ANDROIDX_CONSTRAINTLAYOUT = "constraintlayout-2.2.2";
    public static String ANDROIDX_CONSTRAINTLAYOUT_CORE = "constraintlayout-core-1.1.2";
    public static String ANDROIDX_COORDINATORLAYOUT = "coordinatorlayout-1.4.0";
    public static String ANDROIDX_CORE = "core-1.20.0";
    public static String ANDROIDX_CORE_COMMON = "core-common-2.2.0";
    public static String ANDROIDX_CORE_KTX = "core-ktx-1.20.0";
    public static String ANDROIDX_CORE_RUNTIME = "core-runtime-2.2.0";
    public static String ANDROIDX_CORE_VIEWTREE = "core-viewtree-1.0.0";
    public static String ANDROIDX_CREDENTIALS = "credentials-1.2.0-rc01";
    public static String ANDROIDX_CREDENTIALS_PLAY_SERVICES_AUTH = "credentials-play-services-auth-1.2.0-rc01";
    public static String ANDROIDX_CURSORADAPTER = "cursoradapter-1.0.0";
    public static String ANDROIDX_CUSTOMVIEW = "customview-1.2.0";
    public static String ANDROIDX_CUSTOMVIEW_POOLINGCONTAINER = "customview-poolingcontainer-1.0.0";
    public static String ANDROIDX_DATASTORE_ANDROID = "datastore-android-1.1.7";
    public static String ANDROIDX_DATASTORE_CORE_ANDROID = "datastore-core-android-1.1.7";
    public static String ANDROIDX_DATASTORE_CORE_OKIO_JVM = "datastore-core-okio-jvm-1.1.7";
    public static String ANDROIDX_DATASTORE_PREFERENCES_ANDROID = "datastore-preferences-android-1.1.7";
    public static String ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID = "datastore-preferences-core-android-1.1.7";
    public static String ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF = "datastore-preferences-external-protobuf-1.1.7";
    public static String ANDROIDX_DATASTORE_PREFERENCES_PROTO = "datastore-preferences-proto-1.1.7";
    public static String ANDROIDX_DOCUMENTFILE = "documentfile-1.0.0";
    public static String ANDROIDX_DRAWERLAYOUT = "drawerlayout-1.1.1";
    public static String ANDROIDX_DYNAMICANIMATION = "dynamicanimation-1.1.0";
    public static String ANDROIDX_EMOJI2 = "emoji2-1.3.0";
    public static String ANDROIDX_EMOJI2_VIEWS_HELPER = "emoji2-views-helper-1.3.0";
    public static String ANDROIDX_EXIFINTERFACE = "exifinterface-1.3.6";
    public static String ANDROIDX_FRAGMENT = "fragment-1.9.1";
    public static String ANDROIDX_GRAPHICS_SHAPES_ANDROID = "graphics-shapes-android-1.0.1";
    public static String ANDROIDX_INTERPOLATOR = "interpolator-1.0.0";
    public static String ANDROIDX_LEGACY_SUPPORT_CORE_UI = "legacy-support-core-ui-1.0.0";
    public static String ANDROIDX_LEGACY_SUPPORT_CORE_UTILS = "legacy-support-core-utils-1.0.0";
    public static String ANDROIDX_LEGACY_SUPPORT_V13 = "legacy-support-v13-1.0.0";
    public static String ANDROIDX_LEGACY_SUPPORT_V4 = "legacy-support-v4-1.0.0";
    public static String ANDROIDX_LIFECYCLE_COMMON_JVM = "lifecycle-common-jvm-2.10.0";
    public static String ANDROIDX_LIFECYCLE_LIVEDATA = "lifecycle-livedata-2.10.0";
    public static String ANDROIDX_LIFECYCLE_LIVEDATA_CORE = "lifecycle-livedata-core-2.10.0";
    public static String ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX = "lifecycle-livedata-core-ktx-2.10.0";
    public static String ANDROIDX_LIFECYCLE_PROCESS = "lifecycle-process-2.10.0";
    public static String ANDROIDX_LIFECYCLE_RUNTIME_ANDROID = "lifecycle-runtime-android-2.10.0";
    public static String ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID = "lifecycle-runtime-ktx-android-2.10.0";
    public static String ANDROIDX_LIFECYCLE_SERVICE = "lifecycle-service-2.10.0";
    public static String ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID = "lifecycle-viewmodel-android-2.10.0";
    public static String ANDROIDX_LIFECYCLE_VIEWMODEL_KTX = "lifecycle-viewmodel-ktx-2.10.0";
    public static String ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID = "lifecycle-viewmodel-savedstate-android-2.10.0";
    public static String ANDROIDX_LOADER = "loader-1.1.0";
    public static String ANDROIDX_LOCALBROADCASTMANAGER = "localbroadcastmanager-1.0.0";
    public static String ANDROIDX_MEDIA = "media-1.0.0";
    public static String ANDROIDX_MULTIDEX = "multidex-2.0.1";
    public static String ANDROIDX_NAVIGATIONEVENT_ANDROID = "navigationevent-android-1.0.0";
    public static String ANDROIDX_RECYCLERVIEW = "recyclerview-1.4.0";
    public static String ANDROIDX_ROOM_COMMON = "room-common-2.2.5";
    public static String ANDROIDX_ROOM_RUNTIME = "room-runtime-2.2.5";
    public static String ANDROIDX_RUNTIME_ANNOTATION_ANDROID = "runtime-annotation-android-1.9.0";
    public static String ANDROIDX_SAVEDSTATE_ANDROID = "savedstate-android-1.4.0";
    public static String ANDROIDX_SAVEDSTATE_KTX = "savedstate-ktx-1.4.0";
    public static String ANDROIDX_SLIDINGPANELAYOUT = "slidingpanelayout-1.0.0";
    public static String ANDROIDX_SQLITE = "sqlite-2.1.0";
    public static String ANDROIDX_SQLITE_FRAMEWORK = "sqlite-framework-2.1.0";
    public static String ANDROIDX_STARTUP_RUNTIME = "startup-runtime-1.2.0";
    public static String ANDROIDX_SWIPEREFRESHLAYOUT = "swiperefreshlayout-1.0.0";
    public static String ANDROIDX_TRACING_ANDROID = "tracing-android-2.0.0";
    public static String ANDROIDX_TRANSITION = "transition-1.5.0";
    public static String ANDROIDX_VECTORDRAWABLE = "vectordrawable-1.1.0";
    public static String ANDROIDX_VECTORDRAWABLE_ANIMATED = "vectordrawable-animated-1.1.0";
    public static String ANDROIDX_VERSIONEDPARCELABLE = "versionedparcelable-1.1.1";
    public static String ANDROIDX_VIEWPAGER = "viewpager-1.0.0";
    public static String ANDROIDX_VIEWPAGER2 = "viewpager2-1.1.0-beta02";
    public static String ANDROIDX_WEBKIT = "webkit-1.12.1";
    public static String ANDROIDX_WORK_RUNTIME = "work-runtime-2.7.0";
    public static String ANDROID_YOUTUBE_PLAYER = "core-13.1.0";
    public static String ANIMAL_SNIFFER_ANNOTATIONS = "animal-sniffer-annotations-1.27";
    public static String ANNOTATIONS = "annotations-4.1.1.4";
    public static String CIRCLEIMAGEVIEW = "circleimageview-3.1.0";
    public static String CODEVIEW = "CodeView-0.4.1";
    public static String CORE_COMMON = "core-common-2.0.3";
    public static String ERROR_PRONE_ANNOTATIONS = "error_prone_annotations-2.50.0";
    public static String FAILUREACCESS = "failureaccess-1.0.3";
    public static String FIREBASE_ANNOTATIONS = "firebase-annotations-18.0.0";
    public static String FIREBASE_APPCHECK = "firebase-appcheck-20.0.0";
    public static String FIREBASE_APPCHECK_INTEROP = "firebase-appcheck-interop-18.0.0";
    public static String FIREBASE_AUTH = "firebase-auth-25.0.0";
    public static String FIREBASE_AUTH_INTEROP = "firebase-auth-interop-20.0.0";
    public static String FIREBASE_COMMON = "firebase-common-23.0.0";
    public static String FIREBASE_COMPONENTS = "firebase-components-20.0.0";
    public static String FIREBASE_DATABASE = "firebase-database-23.0.1";
    public static String FIREBASE_DATABASE_COLLECTION = "firebase-database-collection-19.0.0";
    public static String FIREBASE_DATATRANSPORT = "firebase-datatransport-21.0.0";
    public static String FIREBASE_ENCODERS = "firebase-encoders-18.0.0";
    public static String FIREBASE_ENCODERS_JSON = "firebase-encoders-json-19.0.0";
    public static String FIREBASE_ENCODERS_PROTO = "firebase-encoders-proto-17.0.0";
    public static String FIREBASE_FIRESTORE = "firebase-firestore-27.3.0";
    public static String FIREBASE_IID_INTEROP = "firebase-iid-interop-17.1.0";
    public static String FIREBASE_INSTALLATIONS = "firebase-installations-20.0.0";
    public static String FIREBASE_INSTALLATIONS_INTEROP = "firebase-installations-interop-18.0.0";
    public static String FIREBASE_MEASUREMENT_CONNECTOR = "firebase-measurement-connector-19.0.0";
    public static String FIREBASE_MESSAGING = "firebase-messaging-26.0.3";
    public static String FIREBASE_STORAGE = "firebase-storage-23.0.1";
    public static String GLIDE = "glide-5.0.10";
    public static String GLIDE_ANNOTATIONS = "annotations-5.0.10";
    public static String GLIDE_DISKLRUCACHE = "disklrucache-5.0.10";
    public static String GLIDE_GIFDECODER = "gifdecoder-5.0.10";
    public static String GOOGLEID = "googleid-1.1.0";
    public static String GRPC_ANDROID = "grpc-android-1.84.0";
    public static String GRPC_API = "grpc-api-1.84.0";
    public static String GRPC_CONTEXT = "grpc-context-1.84.0";
    public static String GRPC_CORE = "grpc-core-1.84.0";
    public static String GRPC_OKHTTP = "grpc-okhttp-1.84.0";
    public static String GRPC_PROTOBUF_LITE = "grpc-protobuf-lite-1.84.0";
    public static String GRPC_STUB = "grpc-stub-1.84.0";
    public static String GRPC_UTIL = "grpc-util-1.84.0";
    public static String GSON = "gson-2.15.0";
    public static String GUAVA = "guava-33.6.0-android";
    public static String HSDP = "hsdp-2.2.0";
    public static String HTTP_LEGACY_ANDROID = "http-legacy-android-28";
    public static String INTEGRITY = "integrity-1.3.0";
    public static String J2OBJC_ANNOTATIONS = "j2objc-annotations-3.1";
    public static String JAVAX_INJECT = "javax.inject-1";
    public static String JETBRAINS_ANNOTATIONS = "annotations-23.0.0";
    public static String JETBRAINS_KOTLINX_COROUTINES_ANDROID = "kotlinx-coroutines-android-1.10.2";
    public static String JETBRAINS_KOTLINX_COROUTINES_CORE_JVM = "kotlinx-coroutines-core-jvm-1.10.2";
    public static String JETBRAINS_KOTLINX_COROUTINES_PLAY_SERVICES = "kotlinx-coroutines-play-services-1.10.2";
    public static String JETBRAINS_KOTLINX_SERIALIZATION_CORE_JVM = "kotlinx-serialization-core-jvm-1.7.3";
    public static String JETBRAINS_KOTLIN_ANDROID_EXTENSIONS_RUNTIME = "kotlin-android-extensions-runtime-1.9.22";
    public static String JETBRAINS_KOTLIN_PARCELIZE_RUNTIME = "kotlin-parcelize-runtime-1.9.22";
    public static String JETBRAINS_KOTLIN_STDLIB = "kotlin-stdlib-2.4.20";
    public static String JSPECIFY = "jspecify-1.0.0";
    public static String JSR305 = "jsr305-3.0.2";
    public static String LOTTIE = "lottie-6.7.1";
    public static String MATERIAL = "material-1.14.0";
    public static String OKHTTP_ANDROID = "okhttp-android-5.5.1";
    public static String OKIO_JVM = "okio-jvm-3.18.1";
    public static String OTPVIEW = "OTPView-0.1.0";
    public static String PATTERN_LOCK_VIEW = "pattern-lock-view";
    public static String PERFMARK_API = "perfmark-api-0.27.0";
    public static String PLAY_SERVICES_ADS = "play-services-ads-25.6.0";
    public static String PLAY_SERVICES_ADS_API = "play-services-ads-api-25.6.0";
    public static String PLAY_SERVICES_ADS_BASE = "play-services-ads-base-20.0.0";
    public static String PLAY_SERVICES_ADS_IDENTIFIER = "play-services-ads-identifier-18.0.0";
    public static String PLAY_SERVICES_ADS_LITE = "play-services-ads-lite-20.0.0";
    public static String PLAY_SERVICES_APPSET = "play-services-appset-16.0.1";
    public static String PLAY_SERVICES_AUTH = "play-services-auth-22.0.0";
    public static String PLAY_SERVICES_AUTH_API_PHONE = "play-services-auth-api-phone-18.0.2";
    public static String PLAY_SERVICES_AUTH_BASE = "play-services-auth-base-18.0.10";
    public static String PLAY_SERVICES_BASE = "play-services-base-18.9.0";
    public static String PLAY_SERVICES_BASEMENT = "play-services-basement-18.10.0";
    public static String PLAY_SERVICES_CLOUD_MESSAGING = "play-services-cloud-messaging-17.4.0";
    public static String PLAY_SERVICES_FIDO = "play-services-fido-20.1.0";
    public static String PLAY_SERVICES_GASS = "play-services-gass-20.0.0";
    public static String PLAY_SERVICES_GCM = "play-services-gcm-17.0.0";
    public static String PLAY_SERVICES_IID = "play-services-iid-17.0.0";
    public static String PLAY_SERVICES_LOCATION = "play-services-location-21.4.0";
    public static String PLAY_SERVICES_MAPS = "play-services-maps-20.1.0";
    public static String PLAY_SERVICES_MEASUREMENT_BASE = "play-services-measurement-base-20.1.2";
    public static String PLAY_SERVICES_MEASUREMENT_SDK_API = "play-services-measurement-sdk-api-20.1.2";
    public static String PLAY_SERVICES_PLACES_PLACEREPORT = "play-services-places-placereport-17.1.0";
    public static String PLAY_SERVICES_STATS = "play-services-stats-17.0.2";
    public static String PLAY_SERVICES_TASKS = "play-services-tasks-18.4.1";
    public static String PROTOBUF_JAVALITE = "protobuf-javalite-4.36.1";
    public static String PROTOLITE_WELL_KNOWN_TYPES = "protolite-well-known-types-19.0.0";
    public static String RE2J = "re2j-1.6";
    public static String RECAPTCHA = "recaptcha-18.6.1";
    public static String TRANSPORT_API = "transport-api-5.0.0";
    public static String TRANSPORT_BACKEND_CCT = "transport-backend-cct-5.0.0";
    public static String TRANSPORT_RUNTIME = "transport-runtime-5.0.0";
    public static String USER_MESSAGING_PLATFORM = "user-messaging-platform-4.0.0";

    public static final BuiltInLibrary[] KNOWN_BUILT_IN_LIBRARIES = {
            new BuiltInLibrary(ANDROIDX_ACTIVITY, List.of(ANDROIDX_ACTIVITY_KTX, ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_KTX,
            ANDROIDX_CORE_VIEWTREE, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            ANDROIDX_NAVIGATIONEVENT_ANDROID, ANDROIDX_SAVEDSTATE_ANDROID,
            ANDROIDX_TRACING_ANDROID, JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_STDLIB), "androidx.activity"), 

            new BuiltInLibrary(ANDROIDX_ACTIVITY_KTX, List.of(ANDROIDX_ACTIVITY, ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX, ANDROIDX_SAVEDSTATE_KTX,
            JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_ADS_ADSERVICES, List.of(ANDROIDX_ADS_ADSERVICES_JAVA, ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_KTX,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_ADS_ADSERVICES_JAVA, List.of(ANDROIDX_ADS_ADSERVICES, ANDROIDX_ANNOTATION_JVM, ANDROIDX_CONCURRENT_FUTURES,
            ANDROIDX_CORE_KTX, GUAVA, JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_ANNOTATION_EXPERIMENTAL, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_ANNOTATION_JVM, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_APPCOMPAT, List.of(ANDROIDX_ACTIVITY, ANDROIDX_ANNOTATION_JVM, ANDROIDX_APPCOMPAT_RESOURCES,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_CORE_KTX,
            ANDROIDX_CURSORADAPTER, ANDROIDX_CUSTOMVIEW, ANDROIDX_DRAWERLAYOUT,
            ANDROIDX_EMOJI2, ANDROIDX_EMOJI2_VIEWS_HELPER, ANDROIDX_FRAGMENT,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID, ANDROIDX_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLIN_STDLIB, JSPECIFY), "androidx.appcompat"), 

            new BuiltInLibrary(ANDROIDX_APPCOMPAT_RESOURCES, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_APPCOMPAT, ANDROIDX_COLLECTION_JVM,
            ANDROIDX_CORE, ANDROIDX_VECTORDRAWABLE,
            ANDROIDX_VECTORDRAWABLE_ANIMATED, JETBRAINS_KOTLIN_STDLIB, JSPECIFY), "androidx.appcompat.resources"), 

            new BuiltInLibrary(ANDROIDX_ASYNCLAYOUTINFLATER, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE), "androidx.asynclayoutinflater"), 

            new BuiltInLibrary(ANDROIDX_BROWSER, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CONCURRENT_FUTURES, ANDROIDX_CORE,
            ANDROIDX_INTERPOLATOR), "androidx.browser"), 

            new BuiltInLibrary(ANDROIDX_CARDVIEW, List.of(ANDROIDX_ANNOTATION_JVM), "androidx.cardview"), 

            new BuiltInLibrary(ANDROIDX_COLLECTION_JVM, List.of(ANDROIDX_ANNOTATION_JVM, JETBRAINS_KOTLIN_STDLIB, JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_CONCURRENT_FUTURES, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_CONSTRAINTLAYOUT, List.of(ANDROIDX_APPCOMPAT, ANDROIDX_CONSTRAINTLAYOUT_CORE, ANDROIDX_CORE), "androidx.constraintlayout.widget"), 

            new BuiltInLibrary(ANDROIDX_CONSTRAINTLAYOUT_CORE, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_COORDINATORLAYOUT, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE,
            ANDROIDX_CUSTOMVIEW, JETBRAINS_KOTLIN_STDLIB, JSPECIFY), "androidx.coordinatorlayout"), 

            new BuiltInLibrary(ANDROIDX_CORE, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CONCURRENT_FUTURES,
            ANDROIDX_CORE_KTX, ANDROIDX_CORE_VIEWTREE, ANDROIDX_INTERPOLATOR,
            ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_TRACING_ANDROID, ANDROIDX_VERSIONEDPARCELABLE,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            JSPECIFY), "androidx.core"), 

            new BuiltInLibrary(ANDROIDX_CORE_COMMON, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_CORE_KTX, List.of(ANDROIDX_CORE, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_CORE_RUNTIME, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_COMMON)), 

            new BuiltInLibrary(ANDROIDX_CORE_VIEWTREE, List.of(JETBRAINS_KOTLIN_STDLIB), "androidx.core.viewtree"), 

            new BuiltInLibrary(ANDROIDX_CREDENTIALS, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CREDENTIALS_PLAY_SERVICES_AUTH,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB), "androidx.credentials"), 

            new BuiltInLibrary(ANDROIDX_CREDENTIALS_PLAY_SERVICES_AUTH, List.of(ANDROIDX_CREDENTIALS, GOOGLEID, JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_AUTH,
            PLAY_SERVICES_FIDO, PLAY_SERVICES_TASKS), "androidx.credentials.play.services.auth"), 

            new BuiltInLibrary(ANDROIDX_CURSORADAPTER, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_CUSTOMVIEW, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_CUSTOMVIEW_POOLINGCONTAINER, List.of(ANDROIDX_CORE_KTX, JETBRAINS_KOTLIN_STDLIB), "androidx.customview.poolingcontainer"), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            OKIO_JVM)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_CORE_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_DATASTORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_PARCELIZE_RUNTIME, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_CORE_OKIO_JVM, List.of(ANDROIDX_DATASTORE_ANDROID, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            OKIO_JVM)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_PREFERENCES_ANDROID, List.of(ANDROIDX_DATASTORE_ANDROID, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID, List.of(ANDROIDX_DATASTORE_ANDROID, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO, JETBRAINS_KOTLIN_STDLIB,
            OKIO_JVM)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF, List.of(ANDROIDX_DATASTORE_ANDROID, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_PROTO)), 

            new BuiltInLibrary(ANDROIDX_DATASTORE_PREFERENCES_PROTO, List.of(ANDROIDX_DATASTORE_ANDROID, ANDROIDX_DATASTORE_CORE_ANDROID,
            ANDROIDX_DATASTORE_CORE_OKIO_JVM,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_CORE_ANDROID,
            ANDROIDX_DATASTORE_PREFERENCES_EXTERNAL_PROTOBUF)), 

            new BuiltInLibrary(ANDROIDX_DOCUMENTFILE, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_DRAWERLAYOUT, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_CUSTOMVIEW), "androidx.drawerlayout"), 

            new BuiltInLibrary(ANDROIDX_DYNAMICANIMATION, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_EMOJI2, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE,
            ANDROIDX_EMOJI2_VIEWS_HELPER, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_PROCESS, ANDROIDX_STARTUP_RUNTIME)), 

            new BuiltInLibrary(ANDROIDX_EMOJI2_VIEWS_HELPER, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_EMOJI2)), 

            new BuiltInLibrary(ANDROIDX_EXIFINTERFACE, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_FRAGMENT, List.of(ANDROIDX_ACTIVITY_KTX, ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE_COMMON, ANDROIDX_CORE_KTX,
            ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID, ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID, ANDROIDX_LOADER,
            ANDROIDX_SAVEDSTATE_ANDROID, ANDROIDX_TRACING_ANDROID,
            ANDROIDX_VIEWPAGER, JETBRAINS_KOTLIN_STDLIB, JSPECIFY), "androidx.fragment"), 

            new BuiltInLibrary(ANDROIDX_GRAPHICS_SHAPES_ANDROID, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE_KTX, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_INTERPOLATOR, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_LEGACY_SUPPORT_CORE_UI, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_ASYNCLAYOUTINFLATER, ANDROIDX_COORDINATORLAYOUT,
            ANDROIDX_CORE, ANDROIDX_CURSORADAPTER, ANDROIDX_CUSTOMVIEW,
            ANDROIDX_DRAWERLAYOUT, ANDROIDX_INTERPOLATOR,
            ANDROIDX_LEGACY_SUPPORT_CORE_UTILS, ANDROIDX_SLIDINGPANELAYOUT,
            ANDROIDX_SWIPEREFRESHLAYOUT, ANDROIDX_VIEWPAGER)), 

            new BuiltInLibrary(ANDROIDX_LEGACY_SUPPORT_CORE_UTILS, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_DOCUMENTFILE, ANDROIDX_LOADER,
            ANDROIDX_LOCALBROADCASTMANAGER)), 

            new BuiltInLibrary(ANDROIDX_LEGACY_SUPPORT_V13, List.of(ANDROIDX_LEGACY_SUPPORT_V4)), 

            new BuiltInLibrary(ANDROIDX_LEGACY_SUPPORT_V4, List.of(ANDROIDX_CORE, ANDROIDX_FRAGMENT, ANDROIDX_LEGACY_SUPPORT_CORE_UI,
            ANDROIDX_LEGACY_SUPPORT_CORE_UTILS, ANDROIDX_MEDIA)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_COMMON_JVM, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_LIFECYCLE_LIVEDATA,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_LIVEDATA, List.of(ANDROIDX_CORE_COMMON, ANDROIDX_CORE_RUNTIME, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_LIVEDATA_CORE, List.of(ANDROIDX_CORE_COMMON, ANDROIDX_CORE_RUNTIME, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX,
            ANDROIDX_LIFECYCLE_PROCESS, ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLIN_STDLIB, JSPECIFY)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, List.of(ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_LIFECYCLE_LIVEDATA,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_PROCESS, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            ANDROIDX_STARTUP_RUNTIME, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_RUNTIME_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_COMMON, ANDROIDX_CORE_RUNTIME,
            ANDROIDX_CORE_VIEWTREE, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID, JETBRAINS_KOTLIN_STDLIB,
            JSPECIFY), "androidx.lifecycle.runtime"), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_SERVICE, List.of(ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_LIFECYCLE_LIVEDATA,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_VIEWTREE, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB), "androidx.lifecycle.viewmodel"), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_VIEWMODEL_KTX, List.of(ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_LIFECYCLE_LIVEDATA,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LIFECYCLE_VIEWMODEL_SAVEDSTATE_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_KTX, ANDROIDX_LIFECYCLE_COMMON_JVM,
            ANDROIDX_LIFECYCLE_LIVEDATA, ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE_KTX, ANDROIDX_LIFECYCLE_PROCESS,
            ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, ANDROIDX_LIFECYCLE_SERVICE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID,
            ANDROIDX_LIFECYCLE_VIEWMODEL_KTX, ANDROIDX_SAVEDSTATE_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLINX_SERIALIZATION_CORE_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_LOADER, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE,
            ANDROIDX_LIFECYCLE_LIVEDATA_CORE,
            ANDROIDX_LIFECYCLE_VIEWMODEL_ANDROID)), 

            new BuiltInLibrary(ANDROIDX_LOCALBROADCASTMANAGER, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_MEDIA, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_VERSIONEDPARCELABLE), "androidx.media"), 

            new BuiltInLibrary(ANDROIDX_MULTIDEX), 

            new BuiltInLibrary(ANDROIDX_NAVIGATIONEVENT_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_VIEWTREE,
            ANDROIDX_RUNTIME_ANNOTATION_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB), "androidx.navigationevent"), 

            new BuiltInLibrary(ANDROIDX_RECYCLERVIEW, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE,
            ANDROIDX_CUSTOMVIEW, ANDROIDX_CUSTOMVIEW_POOLINGCONTAINER,
            ANDROIDX_VIEWPAGER2), "androidx.recyclerview"), 

            new BuiltInLibrary(ANDROIDX_ROOM_COMMON, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_ROOM_RUNTIME, List.of(ANDROIDX_CORE_RUNTIME, ANDROIDX_ROOM_COMMON, ANDROIDX_SQLITE,
            ANDROIDX_SQLITE_FRAMEWORK)), 

            new BuiltInLibrary(ANDROIDX_RUNTIME_ANNOTATION_ANDROID, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_SAVEDSTATE_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE_KTX, ANDROIDX_CORE_VIEWTREE,
            ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_SAVEDSTATE_KTX,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLINX_SERIALIZATION_CORE_JVM, JETBRAINS_KOTLIN_STDLIB), "androidx.savedstate"), 

            new BuiltInLibrary(ANDROIDX_SAVEDSTATE_KTX, List.of(ANDROIDX_SAVEDSTATE_ANDROID, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_SLIDINGPANELAYOUT, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_CUSTOMVIEW)), 

            new BuiltInLibrary(ANDROIDX_SQLITE, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(ANDROIDX_SQLITE_FRAMEWORK, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_SQLITE)), 

            new BuiltInLibrary(ANDROIDX_STARTUP_RUNTIME, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_LIFECYCLE_COMMON_JVM, ANDROIDX_TRACING_ANDROID), "androidx.startup"), 

            new BuiltInLibrary(ANDROIDX_SWIPEREFRESHLAYOUT, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_INTERPOLATOR)), 

            new BuiltInLibrary(ANDROIDX_TRACING_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(ANDROIDX_TRANSITION, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE,
            ANDROIDX_DYNAMICANIMATION), "androidx.transition"), 

            new BuiltInLibrary(ANDROIDX_VECTORDRAWABLE, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE)), 

            new BuiltInLibrary(ANDROIDX_VECTORDRAWABLE_ANIMATED, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_INTERPOLATOR, ANDROIDX_VECTORDRAWABLE)), 

            new BuiltInLibrary(ANDROIDX_VERSIONEDPARCELABLE, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_COLLECTION_JVM)), 

            new BuiltInLibrary(ANDROIDX_VIEWPAGER, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE, ANDROIDX_CUSTOMVIEW)), 

            new BuiltInLibrary(ANDROIDX_VIEWPAGER2, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_FRAGMENT,
            ANDROIDX_RECYCLERVIEW), "androidx.viewpager2"), 

            new BuiltInLibrary(ANDROIDX_WEBKIT, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM, ANDROIDX_CORE)), 

            new BuiltInLibrary(ANDROIDX_WORK_RUNTIME, List.of(ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_CORE, ANDROIDX_LIFECYCLE_LIVEDATA,
            ANDROIDX_LIFECYCLE_SERVICE, ANDROIDX_ROOM_RUNTIME, ANDROIDX_SQLITE,
            ANDROIDX_SQLITE_FRAMEWORK, ANDROIDX_STARTUP_RUNTIME), "androidx.work"), 

            new BuiltInLibrary(ANDROID_YOUTUBE_PLAYER, List.of(ANDROIDX_LIFECYCLE_RUNTIME_KTX_ANDROID, JETBRAINS_KOTLIN_STDLIB), "com.pierfrancescosoffritti.androidyoutubeplayer"), 

            new BuiltInLibrary(ANIMAL_SNIFFER_ANNOTATIONS), 

            new BuiltInLibrary(ANNOTATIONS), 

            new BuiltInLibrary(CIRCLEIMAGEVIEW, List.of(), "de.hdodenhof.circleimageview"), 

            new BuiltInLibrary(CODEVIEW, List.of(ANDROIDX_APPCOMPAT), "br.tiagohm.codeview"), 

            new BuiltInLibrary(CORE_COMMON, List.of(), "com.google.android.play.corecommon"), 

            new BuiltInLibrary(ERROR_PRONE_ANNOTATIONS), 

            new BuiltInLibrary(FAILUREACCESS), 

            new BuiltInLibrary(FIREBASE_ANNOTATIONS, List.of(JAVAX_INJECT, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(FIREBASE_APPCHECK, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_APPCHECK_INTEROP, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_BASE, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_APPCHECK_INTEROP, List.of(PLAY_SERVICES_BASE, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_AUTH, List.of(ANDROIDX_BROWSER, ANDROIDX_COLLECTION_JVM, ANDROIDX_CREDENTIALS,
            ANDROIDX_CREDENTIALS_PLAY_SERVICES_AUTH, ANDROIDX_FRAGMENT,
            ANDROIDX_LOCALBROADCASTMANAGER, FIREBASE_ANNOTATIONS,
            FIREBASE_APPCHECK_INTEROP, FIREBASE_AUTH_INTEROP, FIREBASE_COMMON,
            FIREBASE_COMPONENTS, INTEGRITY, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_AUTH_API_PHONE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS, RECAPTCHA)), 

            new BuiltInLibrary(FIREBASE_AUTH_INTEROP, List.of(FIREBASE_ANNOTATIONS, FIREBASE_COMMON, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_COMMON, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_CONCURRENT_FUTURES,
            ANDROIDX_DATASTORE_PREFERENCES_ANDROID, FIREBASE_ANNOTATIONS,
            FIREBASE_COMPONENTS, JETBRAINS_KOTLINX_COROUTINES_PLAY_SERVICES,
            JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS), "com.google.firebase"), 

            new BuiltInLibrary(FIREBASE_COMPONENTS, List.of(ANDROIDX_ANNOTATION_JVM, ERROR_PRONE_ANNOTATIONS, FIREBASE_ANNOTATIONS)), 

            new BuiltInLibrary(FIREBASE_DATABASE, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_APPCHECK_INTEROP, FIREBASE_AUTH_INTEROP,
            FIREBASE_COMMON, FIREBASE_COMPONENTS, FIREBASE_DATABASE_COLLECTION,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_DATABASE_COLLECTION, List.of(PLAY_SERVICES_BASE)), 

            new BuiltInLibrary(FIREBASE_DATATRANSPORT, List.of(ANDROIDX_ANNOTATION_JVM, JAVAX_INJECT, TRANSPORT_API, TRANSPORT_BACKEND_CCT,
            TRANSPORT_RUNTIME)), 

            new BuiltInLibrary(FIREBASE_ENCODERS, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(FIREBASE_ENCODERS_JSON, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ENCODERS, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(FIREBASE_ENCODERS_PROTO, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ENCODERS)), 

            new BuiltInLibrary(FIREBASE_FIRESTORE, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ANNOTATIONS, FIREBASE_APPCHECK_INTEROP,
            FIREBASE_AUTH_INTEROP, FIREBASE_COMMON, FIREBASE_COMPONENTS,
            FIREBASE_DATABASE_COLLECTION, GRPC_ANDROID, GRPC_OKHTTP,
            GRPC_PROTOBUF_LITE, GRPC_STUB, JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS, PROTOLITE_WELL_KNOWN_TYPES, RE2J)), 

            new BuiltInLibrary(FIREBASE_IID_INTEROP, List.of(PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_INSTALLATIONS, List.of(ANDROIDX_DATASTORE_PREFERENCES_ANDROID, FIREBASE_ANNOTATIONS, FIREBASE_COMMON,
            FIREBASE_COMPONENTS, FIREBASE_INSTALLATIONS_INTEROP,
            JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_INSTALLATIONS_INTEROP, List.of(FIREBASE_ANNOTATIONS, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(FIREBASE_MEASUREMENT_CONNECTOR, List.of(FIREBASE_ANNOTATIONS, PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(FIREBASE_MESSAGING, List.of(ANDROIDX_ANNOTATION_JVM, ERROR_PRONE_ANNOTATIONS, FIREBASE_COMMON,
            FIREBASE_COMPONENTS, FIREBASE_DATATRANSPORT, FIREBASE_ENCODERS,
            FIREBASE_ENCODERS_JSON, FIREBASE_ENCODERS_PROTO, FIREBASE_IID_INTEROP,
            FIREBASE_INSTALLATIONS, FIREBASE_INSTALLATIONS_INTEROP,
            FIREBASE_MEASUREMENT_CONNECTOR, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_CLOUD_MESSAGING, PLAY_SERVICES_STATS,
            PLAY_SERVICES_TASKS, TRANSPORT_API, TRANSPORT_BACKEND_CCT,
            TRANSPORT_RUNTIME), "com.google.firebase.messaging"), 

            new BuiltInLibrary(FIREBASE_STORAGE, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ANNOTATIONS, FIREBASE_APPCHECK,
            FIREBASE_APPCHECK_INTEROP, FIREBASE_AUTH_INTEROP, FIREBASE_COMMON,
            FIREBASE_COMPONENTS, JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_BASE, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(GLIDE, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_EXIFINTERFACE, ANDROIDX_FRAGMENT,
            ANDROIDX_TRACING_ANDROID, ANDROIDX_VECTORDRAWABLE_ANIMATED,
            ERROR_PRONE_ANNOTATIONS, GLIDE_ANNOTATIONS, GLIDE_DISKLRUCACHE,
            GLIDE_GIFDECODER, JETBRAINS_KOTLIN_STDLIB), "com.bumptech.glide"), 

            new BuiltInLibrary(GLIDE_ANNOTATIONS), 

            new BuiltInLibrary(GLIDE_DISKLRUCACHE, List.of(ANDROIDX_ANNOTATION_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(GLIDE_GIFDECODER, List.of(ANDROIDX_ANNOTATION_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(GOOGLEID, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(GRPC_ANDROID, List.of(GRPC_API, GRPC_CORE, GUAVA)), 

            new BuiltInLibrary(GRPC_API, List.of(GUAVA, JSR305)), 

            new BuiltInLibrary(GRPC_CONTEXT, List.of(GRPC_API)), 

            new BuiltInLibrary(GRPC_CORE, List.of(ANIMAL_SNIFFER_ANNOTATIONS, ANNOTATIONS, GRPC_API, GRPC_CONTEXT, GSON, GUAVA,
            PERFMARK_API)), 

            new BuiltInLibrary(GRPC_OKHTTP, List.of(GRPC_API, GRPC_CORE, GRPC_UTIL, GUAVA, OKIO_JVM, PERFMARK_API)), 

            new BuiltInLibrary(GRPC_PROTOBUF_LITE, List.of(GRPC_API, GUAVA, JSR305, PROTOBUF_JAVALITE)), 

            new BuiltInLibrary(GRPC_STUB, List.of(ANIMAL_SNIFFER_ANNOTATIONS, GRPC_API, GUAVA)), 

            new BuiltInLibrary(GRPC_UTIL, List.of(ANIMAL_SNIFFER_ANNOTATIONS, GRPC_API, GRPC_CORE, GUAVA)), 

            new BuiltInLibrary(GSON, List.of(ERROR_PRONE_ANNOTATIONS)), 

            new BuiltInLibrary(GUAVA, List.of(ERROR_PRONE_ANNOTATIONS, FAILUREACCESS, J2OBJC_ANNOTATIONS, JSPECIFY)), 

            new BuiltInLibrary(HSDP, List.of(ANDROIDX_APPCOMPAT_RESOURCES, PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(HTTP_LEGACY_ANDROID), 

            new BuiltInLibrary(INTEGRITY, List.of(CORE_COMMON, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(J2OBJC_ANNOTATIONS), 

            new BuiltInLibrary(JAVAX_INJECT), 

            new BuiltInLibrary(JETBRAINS_ANNOTATIONS), 

            new BuiltInLibrary(JETBRAINS_KOTLINX_COROUTINES_ANDROID, List.of(JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, List.of(JETBRAINS_ANNOTATIONS, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(JETBRAINS_KOTLINX_COROUTINES_PLAY_SERVICES, List.of(JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(JETBRAINS_KOTLINX_SERIALIZATION_CORE_JVM, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(JETBRAINS_KOTLIN_ANDROID_EXTENSIONS_RUNTIME, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(JETBRAINS_KOTLIN_PARCELIZE_RUNTIME, List.of(JETBRAINS_KOTLIN_ANDROID_EXTENSIONS_RUNTIME, JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(JETBRAINS_KOTLIN_STDLIB, List.of(JETBRAINS_ANNOTATIONS)), 

            new BuiltInLibrary(JSPECIFY), 

            new BuiltInLibrary(JSR305), 

            new BuiltInLibrary(LOTTIE, List.of(ANDROIDX_APPCOMPAT, OKIO_JVM), "com.airbnb.lottie"), 

            new BuiltInLibrary(MATERIAL, List.of(ANDROIDX_ACTIVITY, ANDROIDX_ANNOTATION_EXPERIMENTAL, ANDROIDX_ANNOTATION_JVM,
            ANDROIDX_APPCOMPAT, ANDROIDX_CARDVIEW, ANDROIDX_CONSTRAINTLAYOUT,
            ANDROIDX_COORDINATORLAYOUT, ANDROIDX_CORE, ANDROIDX_CUSTOMVIEW,
            ANDROIDX_DRAWERLAYOUT, ANDROIDX_DYNAMICANIMATION, ANDROIDX_FRAGMENT,
            ANDROIDX_GRAPHICS_SHAPES_ANDROID, ANDROIDX_LIFECYCLE_RUNTIME_ANDROID,
            ANDROIDX_RECYCLERVIEW, ANDROIDX_TRANSITION, ANDROIDX_VECTORDRAWABLE,
            ANDROIDX_VIEWPAGER2, ERROR_PRONE_ANNOTATIONS, JETBRAINS_KOTLIN_STDLIB), "com.google.android.material"), 

            new BuiltInLibrary(OKHTTP_ANDROID, List.of(ANDROIDX_ANNOTATION_JVM, ANDROIDX_STARTUP_RUNTIME, JETBRAINS_KOTLIN_STDLIB,
            OKIO_JVM)), 

            new BuiltInLibrary(OKIO_JVM, List.of(JETBRAINS_KOTLIN_STDLIB)), 

            new BuiltInLibrary(OTPVIEW, List.of(ANDROIDX_APPCOMPAT, ANDROIDX_CORE_KTX), "affan.ahmad.otp"), 

            new BuiltInLibrary(PATTERN_LOCK_VIEW, List.of(ANDROIDX_CORE, JETBRAINS_ANNOTATIONS), "com.andrognito.patternlockview"), 

            new BuiltInLibrary(PERFMARK_API), 

            new BuiltInLibrary(PLAY_SERVICES_ADS, List.of(ANDROIDX_ADS_ADSERVICES, ANDROIDX_ADS_ADSERVICES_JAVA, ANDROIDX_BROWSER,
            ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_DATASTORE_ANDROID,
            ANDROIDX_WEBKIT, JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_ADS_API, PLAY_SERVICES_ADS_IDENTIFIER,
            PLAY_SERVICES_APPSET, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS), "com.google.android.gms.ads.impl"), 

            new BuiltInLibrary(PLAY_SERVICES_ADS_API, List.of(ANDROIDX_BROWSER, ANDROIDX_CORE, ANDROIDX_DATASTORE_ANDROID,
            ANDROIDX_WORK_RUNTIME, HSDP, JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_BASEMENT, PLAY_SERVICES_MEASUREMENT_SDK_API,
            USER_MESSAGING_PLATFORM), "com.google.android.gms.ads"), 

            new BuiltInLibrary(PLAY_SERVICES_ADS_BASE), 

            new BuiltInLibrary(PLAY_SERVICES_ADS_IDENTIFIER, List.of(PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(PLAY_SERVICES_ADS_LITE, List.of(ANDROIDX_WORK_RUNTIME, PLAY_SERVICES_ADS_BASE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_MEASUREMENT_SDK_API, USER_MESSAGING_PLATFORM), "com.google.android.gms.ads"), 

            new BuiltInLibrary(PLAY_SERVICES_APPSET, List.of(PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_AUTH, List.of(ANDROIDX_FRAGMENT, ANDROIDX_LOADER, JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLINX_COROUTINES_PLAY_SERVICES, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_AUTH_API_PHONE, PLAY_SERVICES_AUTH_BASE,
            PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_FIDO,
            PLAY_SERVICES_TASKS), "com.google.android.gms.auth.api"), 

            new BuiltInLibrary(PLAY_SERVICES_AUTH_API_PHONE, List.of(PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_AUTH_BASE, List.of(ANDROIDX_COLLECTION_JVM, PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_BASE, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_FRAGMENT, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS), "com.google.android.gms.base"), 

            new BuiltInLibrary(PLAY_SERVICES_BASEMENT, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_FRAGMENT), "com.google.android.gms.common"), 

            new BuiltInLibrary(PLAY_SERVICES_CLOUD_MESSAGING, List.of(PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_FIDO, List.of(PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_GASS, List.of(PLAY_SERVICES_ADS_BASE, PLAY_SERVICES_ADS_IDENTIFIER, PLAY_SERVICES_ADS_LITE,
            PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_GCM, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, ANDROIDX_LEGACY_SUPPORT_CORE_UTILS,
            PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT, PLAY_SERVICES_IID,
            PLAY_SERVICES_STATS), "com.google.android.gms.gcm"), 

            new BuiltInLibrary(PLAY_SERVICES_IID, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_CORE, PLAY_SERVICES_BASE,
            PLAY_SERVICES_BASEMENT, PLAY_SERVICES_STATS, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_LOCATION, List.of(JETBRAINS_KOTLINX_COROUTINES_ANDROID, JETBRAINS_KOTLINX_COROUTINES_CORE_JVM,
            JETBRAINS_KOTLIN_STDLIB, PLAY_SERVICES_BASE, PLAY_SERVICES_BASEMENT,
            PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(PLAY_SERVICES_MAPS, List.of(ANDROIDX_COLLECTION_JVM, ANDROIDX_FRAGMENT, PLAY_SERVICES_BASE,
            PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS), "com.google.android.gms.maps"), 

            new BuiltInLibrary(PLAY_SERVICES_MEASUREMENT_BASE, List.of(PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(PLAY_SERVICES_MEASUREMENT_SDK_API, List.of(PLAY_SERVICES_BASEMENT, PLAY_SERVICES_MEASUREMENT_BASE)), 

            new BuiltInLibrary(PLAY_SERVICES_PLACES_PLACEREPORT, List.of(PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(PLAY_SERVICES_STATS, List.of(ANDROIDX_LEGACY_SUPPORT_CORE_UTILS, PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(PLAY_SERVICES_TASKS, List.of(PLAY_SERVICES_BASEMENT)), 

            new BuiltInLibrary(PROTOBUF_JAVALITE), 

            new BuiltInLibrary(PROTOLITE_WELL_KNOWN_TYPES, List.of(PROTOBUF_JAVALITE)), 

            new BuiltInLibrary(RE2J), 

            new BuiltInLibrary(RECAPTCHA, List.of(INTEGRITY, JETBRAINS_KOTLINX_COROUTINES_ANDROID,
            JETBRAINS_KOTLINX_COROUTINES_PLAY_SERVICES, JETBRAINS_KOTLIN_STDLIB,
            PLAY_SERVICES_BASEMENT, PLAY_SERVICES_TASKS)), 

            new BuiltInLibrary(TRANSPORT_API, List.of(ANDROIDX_ANNOTATION_JVM)), 

            new BuiltInLibrary(TRANSPORT_BACKEND_CCT, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ENCODERS, FIREBASE_ENCODERS_JSON, TRANSPORT_API,
            TRANSPORT_RUNTIME)), 

            new BuiltInLibrary(TRANSPORT_RUNTIME, List.of(ANDROIDX_ANNOTATION_JVM, FIREBASE_ENCODERS, FIREBASE_ENCODERS_PROTO, JAVAX_INJECT,
            JETBRAINS_KOTLIN_STDLIB, TRANSPORT_API)), 

            new BuiltInLibrary(USER_MESSAGING_PLATFORM, List.of(ANDROIDX_ANNOTATION_JVM, PLAY_SERVICES_BASEMENT)), 

    };

    public static File getLibraryPath(String libraryName) {
        return new File(EXTRACTED_BUILT_IN_LIBRARIES_PATH, libraryName);
    }

    public static String getLibraryPathString(String libraryName) {
        return getLibraryPath(libraryName).getAbsolutePath();
    }

    public static File getLibraryClassesJarPath(String libraryName) {
        return new File(getLibraryPath(libraryName), "classes.jar");
    }

    public static String getLibraryClassesJarPathString(String libraryName) {
        return getLibraryClassesJarPath(libraryName).getAbsolutePath();
    }

    public static File getLibraryDexFile(String libraryName) {
        return new File(EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH, libraryName + ".dex");
    }

    public static String getLibraryDexFilePath(String libraryName) {
        return new File(EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH, libraryName + ".dex").getAbsolutePath();
    }

    /**
     * @throws IllegalArgumentException Thrown if the specified library doesn't have any assets.
     */
    public static File getLibraryAssets(String libraryName) {
        Jp library = new Jp(libraryName);

        if (library.hasAssets()) {
            return new File(EXTRACTED_BUILT_IN_LIBRARIES_PATH, libraryName + File.separator + "assets");
        } else {
            throw new IllegalArgumentException("Built-in library '" + libraryName + "' doesn't have any assets.");
        }
    }

    /**
     * @throws IllegalArgumentException Thrown if the specified library doesn't have any assets.
     */
    public static String getLibraryAssetsPath(String libraryName) {
        return getLibraryAssets(libraryName).getAbsolutePath();
    }

    public static File getLibraryResources(String libraryName) {
        Jp library = new Jp(libraryName);

        if (library.hasResources()) {
            return new File(EXTRACTED_BUILT_IN_LIBRARIES_PATH, libraryName + File.separator + "res");
        } else {
            throw new IllegalArgumentException("Built-in library '" + libraryName + "' doesn't have any resources.");
        }
    }

    public static String getLibraryResourcesPath(String libraryName) {
        return getLibraryResources(libraryName).getAbsolutePath();
    }

    public static File getLibraryProguardConfiguration(String libraryName) {
        return new File(EXTRACTED_BUILT_IN_LIBRARIES_PATH, libraryName + File.separator + "proguard.txt");
    }

    public static String getLibraryProguardConfigurationPath(String libraryName) {
        return getLibraryProguardConfiguration(libraryName).getAbsolutePath();
    }

    public static void extractCompileAssets(@NonNull BuildProgressReceiver... progressReceivers) {
        if (!EXTRACTED_COMPILE_ASSETS_PATH.exists()) {
            if (!EXTRACTED_COMPILE_ASSETS_PATH.mkdirs()) {
                throw new RuntimeException(new IOException("Failed to create directory " + EXTRACTED_COMPILE_ASSETS_PATH));
            }
        }

        String testkeyArchiveName = "testkey.zip";

        String testkeyArchivePath = new File(BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH, testkeyArchiveName).getAbsolutePath();
        String testkeyDirectoryPath = new File(BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH, "testkey").getAbsolutePath();

        String baseAssetsPath = "libs" + File.separator;
        oB fileUtil = new oB(false);

        maybeExtractAndroidJar(progressReceivers);

        if (!areBuiltInLibrariesReady()) {
            try {
                downloadAndExtractBuiltInLibraries(progressReceivers);
            } catch (IOException e) {
                throw new RuntimeException("Built-in libraries are not downloaded. Please connect to the internet and download them.", e);
            }
        }
        maybeExtractCoreLambdaStubsJar();
        if (ProjectBuilder.hasFileChanged(baseAssetsPath + testkeyArchiveName, testkeyArchivePath)) {
            for (BuildProgressReceiver receiver : progressReceivers) {
                receiver.onProgress("Extracting built-in signing keys...", 6);
            }
            /* Delete the directory */
            fileUtil.b(testkeyDirectoryPath);
            /* Create the directories */
            fileUtil.f(testkeyDirectoryPath);
            /* Extract testkey.zip to testkey/ */
            new KB().a(testkeyArchivePath, testkeyDirectoryPath);
        }
    }

    public static class LibraryRelease {
        public final String tagName;
        public final String title;
        public final String dexsUrl;
        public final String libsUrl;
        public final String dexsSha256;
        public final String libsSha256;
        public final String androidJarUrl;
        public final String androidJarSha256;
        public final long dexsSize;
        public final long libsSize;
        public final long androidJarSize;

        public LibraryRelease(
                String tagName,
                String title,
                String dexsUrl,
                String libsUrl,
                String dexsSha256,
                String libsSha256,
                long dexsSize,
                long libsSize
        ) {
            this(tagName, title, dexsUrl, libsUrl, dexsSha256, libsSha256, dexsSize, libsSize, null, null, -1);
        }

        public LibraryRelease(
                String tagName,
                String title,
                String dexsUrl,
                String libsUrl,
                String dexsSha256,
                String libsSha256,
                long dexsSize,
                long libsSize,
                String androidJarUrl,
                String androidJarSha256,
                long androidJarSize
        ) {
            this.tagName = tagName;
            this.title = title;
            this.dexsUrl = dexsUrl;
            this.libsUrl = libsUrl;
            this.dexsSha256 = dexsSha256;
            this.libsSha256 = libsSha256;
            this.dexsSize = dexsSize;
            this.libsSize = libsSize;
            this.androidJarUrl = androidJarUrl;
            this.androidJarSha256 = androidJarSha256;
            this.androidJarSize = androidJarSize;
        }

        public String displayName() {
            if (title != null && !title.isEmpty() && !title.equals(tagName)) {
                return title;
            }
            return tagName;
        }
    }

    public static String getInstalledBuiltInLibrariesVersion() {
        File versionFile = new File(EXTRACTED_COMPILE_ASSETS_PATH, VERSION_MARKER_NAME);
        if (!versionFile.isFile()) {
            return null;
        }
        try {
            String version = Files.readString(versionFile.toPath(), StandardCharsets.UTF_8).trim();
            return version.isEmpty() ? null : version;
        } catch (IOException e) {
            return null;
        }
    }

    public static boolean areBuiltInLibrariesReady() {
        if (!EXTRACTED_BUILT_IN_LIBRARIES_PATH.isDirectory() || !EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH.isDirectory()) {
            return false;
        }
        String[] libs = EXTRACTED_BUILT_IN_LIBRARIES_PATH.list();
        String[] dexs = EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH.list();
        return libs != null && libs.length > 0 && dexs != null && dexs.length > 0
                && getInstalledBuiltInLibrariesVersion() != null;
    }

    private static OkHttpClient createHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
    }

    public static List<LibraryRelease> fetchAvailableLibraryReleases() throws IOException {
        OkHttpClient client = createHttpClient();
        Request request = new Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + " while fetching releases");
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("Empty response body");
            }
            JSONArray array = new JSONArray(body.string());
            List<LibraryRelease> releases = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                if (obj.optBoolean("draft", false)) {
                    continue;
                }
                String tagName = obj.optString("tag_name", "");
                String name = obj.optString("name", tagName);
                JSONArray assets = obj.optJSONArray("assets");
                if (assets == null) {
                    continue;
                }
                String dexsUrl = null, libsUrl = null, androidJarUrl = null;
                String dexsSha = null, libsSha = null, androidJarSha = null;
                long dexsSize = -1, libsSize = -1, androidJarSize = -1;
                for (int j = 0; j < assets.length(); j++) {
                    JSONObject asset = assets.getJSONObject(j);
                    String assetName = asset.optString("name", "");
                    String url = asset.optString("browser_download_url", "");
                    long size = asset.optLong("size", -1);
                    String digest = asset.optString("digest", "");
                    String sha = digest.startsWith("sha256:") ? digest.substring("sha256:".length()) : null;
                    if ("dexs.zip".equals(assetName)) {
                        dexsUrl = url;
                        dexsSize = size;
                        dexsSha = sha;
                    } else if ("libs.zip".equals(assetName)) {
                        libsUrl = url;
                        libsSize = size;
                        libsSha = sha;
                    } else if ("android.jar.zip".equals(assetName)) {
                        androidJarUrl = url;
                        androidJarSize = size;
                        androidJarSha = sha;
                    }
                }
                if (dexsUrl != null && !dexsUrl.isEmpty() && libsUrl != null && !libsUrl.isEmpty()) {
                    releases.add(new LibraryRelease(tagName, name, dexsUrl, libsUrl, dexsSha, libsSha, dexsSize, libsSize, androidJarUrl, androidJarSha, androidJarSize));
                }
            }
            return releases;
        } catch (JSONException e) {
            throw new IOException("Invalid releases JSON", e);
        }
    }

    public static synchronized void downloadAndExtractBuiltInLibraries(@NonNull BuildProgressReceiver... progressReceivers) throws IOException {
        List<LibraryRelease> releases = fetchAvailableLibraryReleases();
        if (releases.isEmpty()) {
            throw new IOException("No library releases available");
        }
        downloadAndExtractBuiltInLibraries(releases.get(0), progressReceivers);
    }

    public static synchronized void downloadAndExtractBuiltInLibraries(
            @NonNull LibraryRelease release,
            @NonNull BuildProgressReceiver... progressReceivers
    ) throws IOException {
        if (!EXTRACTED_COMPILE_ASSETS_PATH.exists() && !EXTRACTED_COMPILE_ASSETS_PATH.mkdirs()) {
            throw new IOException("Failed to create directory " + EXTRACTED_COMPILE_ASSETS_PATH);
        }

        File versionFile = new File(EXTRACTED_COMPILE_ASSETS_PATH, VERSION_MARKER_NAME);
        if (versionFile.exists()) {
            versionFile.delete();
        }

        OkHttpClient client = createHttpClient();
        File dexsTmp = new File(EXTRACTED_COMPILE_ASSETS_PATH, "dexs.zip.tmp");
        File libsTmp = new File(EXTRACTED_COMPILE_ASSETS_PATH, "libs.zip.tmp");
        File androidJarTmp = new File(EXTRACTED_COMPILE_ASSETS_PATH, "android.jar.zip.tmp");
        File downloadedAndroidJarMarker = new File(EXTRACTED_COMPILE_ASSETS_PATH, "android.jar.downloaded");
        boolean hasAndroidJar = release.androidJarUrl != null && !release.androidJarUrl.isEmpty();
        oB fileUtil = new oB(false);

        try {
            downloadAndVerify(client, release.dexsUrl, dexsTmp, release.dexsSha256, release.dexsSize, "dexs.zip", 0, 20, progressReceivers);
            downloadAndVerify(client, release.libsUrl, libsTmp, release.libsSha256, release.libsSize, "libs.zip", 20, hasAndroidJar ? 45 : 70, progressReceivers);
            if (hasAndroidJar) {
                downloadAndVerify(client, release.androidJarUrl, androidJarTmp, release.androidJarSha256, release.androidJarSize, "android.jar.zip", 65, 25, progressReceivers);
            }

            notifyProgress(progressReceivers, SketchApplication.getContext().getString(R.string.download_libraries_status_extracting, "dexs.zip"), 90);
            fileUtil.b(EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH.getAbsolutePath());
            fileUtil.f(EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH.getAbsolutePath());
            new KB().a(dexsTmp.getAbsolutePath(), EXTRACTED_BUILT_IN_LIBRARY_DEX_FILES_PATH.getAbsolutePath());

            notifyProgress(progressReceivers, SketchApplication.getContext().getString(R.string.download_libraries_status_extracting, "libs.zip"), 95);
            fileUtil.b(EXTRACTED_BUILT_IN_LIBRARIES_PATH.getAbsolutePath());
            fileUtil.f(EXTRACTED_BUILT_IN_LIBRARIES_PATH.getAbsolutePath());
            new KB().a(libsTmp.getAbsolutePath(), EXTRACTED_BUILT_IN_LIBRARIES_PATH.getAbsolutePath());

            if (hasAndroidJar) {
                notifyProgress(progressReceivers, SketchApplication.getContext().getString(R.string.download_libraries_status_extracting, "android.jar.zip"), 98);
                fileUtil.c(EXTRACTED_COMPILE_ASSETS_PATH.getAbsolutePath() + File.separator + "android.jar");
                new KB().a(androidJarTmp.getAbsolutePath(), EXTRACTED_COMPILE_ASSETS_PATH.getAbsolutePath());
                Files.writeString(downloadedAndroidJarMarker.toPath(), release.tagName, StandardCharsets.UTF_8);
            } else if (downloadedAndroidJarMarker.exists()) {
                downloadedAndroidJarMarker.delete();
            }

            Files.writeString(versionFile.toPath(), release.tagName, StandardCharsets.UTF_8);
            notifyProgress(progressReceivers, SketchApplication.getContext().getString(R.string.download_libraries_status_completed), 100);
        } finally {
            dexsTmp.delete();
            libsTmp.delete();
            androidJarTmp.delete();
        }
    }

    private static void downloadAndVerify(
            OkHttpClient client,
            String url,
            File targetFile,
            String expectedSha256,
            long expectedSize,
            String displayName,
            int baseProgress,
            int progressSpan,
            BuildProgressReceiver[] progressReceivers
    ) throws IOException {
        Request request = new Request.Builder().url(url).build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + " while downloading " + displayName);
            }
            ResponseBody body = response.body();
            if (body == null) {
                throw new IOException("Empty response body for " + displayName);
            }

            long totalBytes = body.contentLength() > 0 ? body.contentLength() : expectedSize;
            long downloaded = 0;
            int lastPercent = -1;
            MessageDigest digest = expectedSha256 != null ? MessageDigest.getInstance("SHA-256") : null;

            try (InputStream in = body.byteStream();
                 OutputStream out = new FileOutputStream(targetFile)) {
                byte[] buffer = new byte[16384];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    if (digest != null) {
                        digest.update(buffer, 0, read);
                    }
                    downloaded += read;
                    if (totalBytes > 0) {
                        int percent = (int) ((downloaded * 100L) / totalBytes);
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            int overall = baseProgress + (percent * progressSpan) / 100;
                            String msg = SketchApplication.getContext().getString(
                                    R.string.download_libraries_status_downloading, displayName, percent);
                            notifyProgress(progressReceivers, msg, overall);
                        }
                    } else if (lastPercent == -1) {
                        lastPercent = 0;
                        String msg = SketchApplication.getContext().getString(
                                R.string.download_libraries_status_downloading, displayName, 0);
                        notifyProgress(progressReceivers, msg, -1);
                    }
                }
            }

            if (expectedSize > 0 && downloaded != expectedSize) {
                targetFile.delete();
                throw new IOException("Size mismatch for " + displayName);
            }
            if (digest != null && expectedSha256 != null) {
                String actualSha256 = toHex(digest.digest());
                if (!expectedSha256.equalsIgnoreCase(actualSha256)) {
                    targetFile.delete();
                    throw new IOException("Checksum mismatch for " + displayName);
                }
            }
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 unavailable", e);
        }
    }

    private static void notifyProgress(BuildProgressReceiver[] receivers, String message, int progress) {
        if (receivers == null) {
            return;
        }
        for (BuildProgressReceiver receiver : receivers) {
            if (receiver != null) {
                receiver.onProgress(message, progress);
            }
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.US, "%02x", b));
        }
        return sb.toString();
    }

    public static void maybeExtractAndroidJar(@NonNull BuildProgressReceiver... receivers) {
        File extractedAndroidJar = new File(EXTRACTED_COMPILE_ASSETS_PATH, "android.jar");
        File downloadedAndroidJarMarker = new File(EXTRACTED_COMPILE_ASSETS_PATH, "android.jar.downloaded");
        if (downloadedAndroidJarMarker.isFile() && extractedAndroidJar.isFile()) {
            return;
        }
        String androidJarArchiveName = "android.jar.zip";
        String androidJarPath = new File(EXTRACTED_COMPILE_ASSETS_PATH, androidJarArchiveName).getAbsolutePath();
        if (ProjectBuilder.hasFileChanged("libs" + File.separator + androidJarArchiveName, androidJarPath)) {
            for (BuildProgressReceiver receiver : receivers) {
                receiver.onProgress("Extracting built-in android.jar...", 7);
            }
            /* Delete android.jar */
            new oB().c(extractedAndroidJar.getAbsolutePath());
            /* Extract android.jar.zip to android.jar */
            new KB().a(androidJarPath, EXTRACTED_COMPILE_ASSETS_PATH.getAbsolutePath());
        }
    }

    public static void maybeExtractCoreLambdaStubsJar() {
        String coreLambdaStubsJarName = "core-lambda-stubs.jar";
        String coreLambdaStubsJarPath = new File(BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH, coreLambdaStubsJarName).getAbsolutePath();
        ProjectBuilder.hasFileChanged("libs" + File.separator + coreLambdaStubsJarName, coreLambdaStubsJarPath);
    }

    public static class BuiltInLibrary implements Parcelable {
        private final String name;
        private final List<String> dependencyNames;
        private final String packageName;
        private final boolean hasResources;

        /**
         * @param packageName Can be <code>null</code> for no resources, though then
         *                    {@link #BuiltInLibrary(String, List)} is advised.
         */
        public BuiltInLibrary(String name, List<String> dependencyNames, String packageName) {
            this.name = name;
            this.dependencyNames = dependencyNames;
            this.packageName = packageName;
            hasResources = packageName != null;
        }

        /**
         * Constructs a {@link BuiltInLibrary} with specified dependencies but no resources.
         */
        public BuiltInLibrary(String name, List<String> dependencyNames) {
            this(name, dependencyNames, null);
        }

        /**
         * Constructs a {@link BuiltInLibrary} with no dependencies and resources.
         */
        public BuiltInLibrary(String name) {
            this(name, List.of());
        }

        protected BuiltInLibrary(Parcel in) {
            name = in.readString();
            dependencyNames = in.createStringArrayList();
            packageName = in.readString();
            hasResources = in.readInt() != 0;
        }

        public static final Creator<BuiltInLibrary> CREATOR = new Creator<>() {
            @Override
            public BuiltInLibrary createFromParcel(Parcel in) {
                return new BuiltInLibrary(in);
            }

            @Override
            public BuiltInLibrary[] newArray(int size) {
                return new BuiltInLibrary[size];
            }
        };

        public static Optional<BuiltInLibrary> ofName(String name) {
            for (BuiltInLibrary builtInLibrary : KNOWN_BUILT_IN_LIBRARIES) {
                if (builtInLibrary.getName().equals(name)) {
                    return Optional.of(builtInLibrary);
                }
            }

            return Optional.empty();
        }

        public String getName() {
            return name;
        }

        public List<String> getDependencyNames() {
            return dependencyNames;
        }

        public Optional<String> getPackageName() {
            return packageName == null ? Optional.empty() : Optional.of(packageName);
        }

        public boolean hasResources() {
            return hasResources;
        }

        @Override
        @NonNull
        public String toString() {
            return "BuiltInLibrary{" +
                    "name='" + name + '\'' +
                    ", dependencyNames=" + dependencyNames +
                    ", packageName='" + packageName + '\'' +
                    ", hasResources=" + hasResources +
                    '}';
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(name);
            dest.writeStringList(dependencyNames);
            dest.writeString(packageName);
            dest.writeInt(hasResources ? 1 : 0);
        }
    }
}
