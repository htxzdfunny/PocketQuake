# Third Party Notices

PocketQuake is licensed under the Apache License, Version 2.0. This file records notable third-party software, SDKs, services, and reference materials used or referenced by this project. It is informational and does not replace the original licenses, service terms, or provider documentation.

## Bundled or Linked Dependencies

| Component | Purpose | License or Terms |
| --- | --- | --- |
| Android Gradle Plugin | Android build tooling | Apache License 2.0 |
| Kotlin and Kotlin Gradle Plugin | Kotlin language and build tooling | Apache License 2.0 |
| AndroidX Core, Lifecycle, Navigation, DataStore, Test, Espresso | Android application framework libraries | Apache License 2.0 |
| Jetpack Compose and Material 3 | UI framework and components | Apache License 2.0 |
| OkHttp | HTTP and WebSocket client | Apache License 2.0 |
| Kotlinx Coroutines | Asynchronous programming | Apache License 2.0 |
| Kotlinx Serialization JSON | JSON serialization and parsing | Apache License 2.0 |
| JUnit 4 | JVM unit testing | Eclipse Public License 1.0 |
| Gradle Wrapper | Project build bootstrap | Apache License 2.0 |
| 高德 Android 定位 SDK (`com.amap.api:location`) | Optional user-triggered location lookup | 高德开放平台相关服务协议、SDK 条款和隐私合规要求 |

## External Data Sources and Network Services

PocketQuake may connect to external earthquake information services, including Wolfx, FAN Studio, CENC/CEA-related public feeds, P2PQuake-related public ecosystems, and other compatible WebSocket or HTTP data sources.

These services are not bundled with this repository. Their data, availability, rate limits, redistribution permissions, accuracy, and continuity are governed by their respective providers. PocketQuake is not an official government or earthquake agency client, and all earthquake information should be treated as auxiliary reference only.

## Reference Projects and Materials

The project has used the following public projects or products as references for data-source ecosystem research, product boundaries, disclaimers, or user-experience comparison:

- `kanameishi`
- `scratch-realtime-earthquake-viewer` / SREV
- 地牛 Wake Up! (`eew.earthquake.tw`)

Unless explicitly stated in source files, PocketQuake does not copy source code, binary assets, sound assets, icons, or trademarked materials from these references. If future changes import third-party code or assets, their original license and attribution requirements must be added here before distribution.

## Android App Distribution Notes

- The Apache License 2.0 applies to PocketQuake source code in this repository unless a file states otherwise.
- Third-party libraries and SDKs remain under their own licenses or service terms.
- API keys, service credentials, and provider-specific configuration must not be committed to the repository.
- Distribution packages should include `LICENSE` and this notice file where practical.
