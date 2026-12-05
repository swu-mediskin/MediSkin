plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.mediskin"
    compileSdk = 34
    // 안드로이드 15 대응을 위해 35로 상향 권장

    defaultConfig {
        applicationId = "com.example.mediskin"
        minSdk = 28
        targetSdk = 34 // 출시 규정에 맞게 34 유지 (또는 필요시 35)
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // ⭐ [추가] 16KB 페이지 크기 호환성 문제 해결을 위한 설정
    packaging {
        jniLibs {
            // 네이티브 라이브러리를 16KB 경계에 맞춰 패키징하도록 강제
            useLegacyPackaging = false
        }
    }

    // UI 작업을 편하게 하기 위한 ViewBinding 활성화 (선택 사항)
    buildFeatures {
        viewBinding = true
    }
    sourceSets {
        getByName("main") {
            assets {
                srcDirs("src\\main\\assets", "src\\main\\assets")
            }
        }
    }
}

dependencies {
    // 버전 카탈로그(libs) 사용 부분
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // 테스트 라이브러리
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // 네트워크 통신 (Retrofit & OkHttp)
    // 최신 버전인 2.11.0 이상을 사용하면 16KB 관련 이슈에서 더 자유롭습니다.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.airbnb.android:lottie:6.0.0")

    // 카메라 기능 (CameraX)
    val camerax_version = "1.3.4" // 안정화된 최신 패치 버전으로 상향
    implementation("androidx.camera:camera-core:${camerax_version}")
    implementation("androidx.camera:camera-camera2:${camerax_version}")
    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
    implementation("androidx.camera:camera-view:${camerax_version}")
    implementation("androidx.camera:camera-extensions:${camerax_version}")

    implementation("com.google.android.material:material:1.9.0")
    // 이미지 로딩 라이브러리 (Glide)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
}