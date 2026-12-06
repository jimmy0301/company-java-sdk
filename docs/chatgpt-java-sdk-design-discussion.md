# Java SDK / Common Lib 設計討論（整理自 ChatGPT 對話）

- 來源：https://chatgpt.com/share/6b150828-f738-83ee-8234-521f5b86c421
- 標題：設計 Java SDK Common Lib
- 對話日期：2026-12-06
- 說明：以下是對話內容的結構化整理，不是逐字稿。ChatGPT 的建議不等於本專案的決策，已決定的項目以 `decisions/` 為準。

## 0. 使用者提供的前提（依序）

| 順序 | 使用者輸入 |
|---|---|
| 1 | 想做 Java SDK（common lib）給團隊用 |
| 2 | 問：SDK 能否單獨引用？實際架構？ |
| 3 | 會發佈到公司 Nexus |
| 4 | Nexus 版本 3、發布方式 Azure（Azure DevOps Pipeline） |
| 5 | 定位：使用範圍 internal、維護方式 central、支援專案 both（Spring Boot 與一般 Java） |
| 6 | 先做 http client |
| 7 | 使用 Spring Boot 4.2.0 |
| 8 | Java baseline 21 |

## 1. 整體架構

### 1.1 Monorepo + Maven multi-module + 獨立 artifact
- 所有 SDK 原始碼放同一個 Git repo，每個模組是獨立 Maven module，各自產生 JAR，各自發布到 Nexus。
- 使用端只引用需要的 artifact，不需要 clone SDK repo。
- 多模組是原始碼組織方式，獨立發布是 artifact 管理方式，兩者不要混為一談。
- 好處：跨模組修改可在單一 PR 完成，release 時版本一致，中央團隊容易管品質。

### 1.2 模組分層
1. **Pure Java**：`sdk-core`、`sdk-json`、`sdk-validation`，不依賴 Spring。
2. **Technology Integration**：`sdk-mongodb`、`sdk-nats`、`sdk-http`，整合技術但不強制 Spring Boot。
3. **Spring Boot Integration**：各 `*-spring-boot-starter`，只負責 AutoConfiguration 與 Properties，不實作功能本身。

範例（MongoDB）：`sdk-mongodb` 放 `MongoAuditService` 等邏輯；`sdk-mongodb-spring-boot-starter` 放 `MongoAutoConfiguration`、`MongoAuditProperties`、`AutoConfiguration.imports`。

### 1.3 依賴規則
- `sdk-core` 不依賴其他功能模組，也不依賴 Spring。
- 各功能模組只依賴 core，不互相依賴（Logging 不依賴 Security，MongoDB 不依賴 Web）。
- Starter 依賴 library，不反過來。
- 禁止循環依賴，用 ArchUnit 在 CI 檢查。
- `sdk-core` 不要變成萬用垃圾桶，只放真正跨模組的基礎能力。

### 1.4 目錄結構（ChatGPT 建議）
```text
company-java-sdk/
├── pom.xml                  # Parent + Aggregator
├── sdk-bom/
├── sdk-core/
├── sdk-logging/ sdk-security/ sdk-web/ sdk-mongodb/ sdk-nats/ ...
├── starters/
│   ├── sdk-logging-spring-boot-starter/
│   ├── sdk-web-spring-boot-starter/
│   └── sdk-security-spring-boot-starter/
├── .mvn/settings.xml        # 不含明碼密碼
└── azure-pipelines.yml
```

## 2. POM 設計

- **Root/Parent POM**（建議命名 `company-java-sdk-parent`）：管理 modules、Java 版本、plugin 版本、`distributionManagement`。Parent 也必須發布到 Nexus，使用端才能解析。
- **BOM**（`sdk-bom`）：給使用端用的版本管理入口，只管版本，不會自動引入所有模組。Parent 負責建置繼承，BOM 負責使用端依賴版本，兩者不要混。
- 使用端用法：
```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.company.sdk</groupId>
      <artifactId>sdk-bom</artifactId>
      <version>1.1.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>
```
- 模組間依賴範例：`sdk-logging` 依賴 `sdk-core`，版本用 `${project.version}`。

## 3. Nexus Repository 3

| Repository | Type | Version policy | 用途 |
|---|---|---|---|
| `maven-releases` | Hosted | Release | 正式版，**Disable redeploy**，Layout Strict |
| `maven-snapshots` | Hosted | Snapshot | 開發版，Allow redeploy |
| `maven-central-proxy` | Proxy | Mixed | 代理 `https://repo.maven.apache.org/maven2/` |
| `maven-public` | Group | Mixed | 統一下載入口（含上面三者） |

- 發布寫 Hosted，下載走 Group。
- 可選 `maven-public-release`（只含 Release + Central Proxy）以限制 Snapshot 使用。
- 角色：`sdk-publisher`（Hosted 的 Add / Edit / Read）、`sdk-consumer`（`maven-public` Read）。不要讓一般開發者用 Admin 帳號發布。

## 4. settings.xml

- `distributionManagement`（POM）決定發布到哪；`servers`（settings.xml）提供帳密；`mirrors` 決定依賴從哪下載。三者用途不同，`server.id` 必須與 `distributionManagement` 的 id 一致。
- 帳密不進 Git：發布用 settings 放 Azure DevOps **Secure Files**（Pipelines → Library → Secure files），限制只有 release pipeline 可用。
- 讀取與發布可拆兩份 settings（read-only、publish）；Nexus 若允許匿名讀取可省略 read-only。
- 使用端 `~/.m2/settings.xml`：mirror `mirrorOf *` 指向 `maven-public`。

## 5. Azure DevOps Pipeline

| 事件 | 動作 | 發布位置 |
|---|---|---|
| PR → main | compile + unit test（`mvn clean verify`） | 不發布，不給發布帳密 |
| merge → main | build + test + deploy | Snapshot（POM 必須是 `-SNAPSHOT`，否則失敗或跳過） |
| 建立 tag `v*` | build + test + deploy | Release（tag 版本必須與 POM 版本一致，且不可為 SNAPSHOT） |

重點：
- 發布用 Secure File 只在 main 與 `refs/tags/v*` 才下載。
- 正式 release 由 tag 指到固定 commit 建置，可追溯。
- `mvn clean deploy` 一次完成 reactor build，不需要每個模組一條 pipeline。
- 初期可用 `JavaToolInstaller`、`DownloadSecureFile`、bash step 組成。

## 6. 版本與 Release 流程

- 第一階段：**所有模組統一版本**（artifact 仍可獨立引用），之後再考慮獨立版本（需要變更偵測、依賴影響分析、選擇性建置與發布）。
- 生命週期：`1.1.0-SNAPSHOT`（日常開發，發 snapshots）→ `1.1.0`（tag `v1.1.0`，發 releases）→ `1.2.0-SNAPSHOT`。
- ChatGPT 建議的做法：`mvn versions:set -DnewVersion=1.1.0 -DprocessAllModules=true -DgenerateBackupPoms=false`，commit 後打 tag。
- Release Gate：
  - 單元測試與整合測試通過
  - ArchUnit 通過
  - API 相容性檢查通過（japicmp / Revapi）
  - 依賴漏洞掃描通過（OWASP Dependency-Check）
  - POM 版本與 tag 一致
  - Nexus 不存在相同正式版本
  - 保存 artifact 的 SHA-256 與發布紀錄

## 7. 治理（internal / central / both）

### 7.1 原則
中央團隊負責架構、品質、版本與發布；使用團隊可以提需求、提交程式碼、回報問題，但不能直接控制正式發布。採 Open Contribution、非 Open Release。

### 7.2 Git 與權限
- `main` 禁止直接 push，必須 PR，至少一位 SDK Maintainer approve。
- release tag 只由 Release Manager 或受控 pipeline 建立。
- Nexus release 發布只由 Azure Pipeline 專用帳號執行。
- 角色：Platform Team（Admin/Maintain）、SDK Maintainer（Review/Approve）、一般開發者（Read/Contribute）、CI Service Account（Build/Publish）。

### 7.3 Module ownership
中央管理、領域分工。例：core / validation 由 Core Maintainer；logging 由 Observability Maintainer；security 由 Security Maintainer；web 由 Web Maintainer；mongodb 由 Data Maintainer；nats 由 Messaging Maintainer；bom 由 Architecture Owner；starters 對應各模組 owner。同一人可兼任多個 owner。以 `CODEOWNERS` 或 Azure Repos Required Reviewers 落實。

### 7.4 新功能提案的五個問題
1. 是否有兩個以上團隊需要？
2. 是否屬於技術基礎能力（而非業務邏輯）？
3. 是否已有成熟的現成 library？
4. 是否增加其他模組耦合？
5. 是否有長期維護與測試能力？

適合放 SDK：Correlation ID、JWT 驗證工具、Mongo Audit 基礎、HTTP Client retry policy、共用 Exception。不適合：特定專案業務計算、特定系統 DTO、某團隊 Entity、特定產品 workflow、只有一個專案用的 helper。

### 7.5 PR template 欄位
Description、SDK Module、Change Type（Feature/Bug fix/Refactoring/Breaking）、Compatibility（向下相容、Java 版本、Spring Boot 相容性）、Testing、Documentation。

## 8. 版本相容性與長期維護

- 語意化版本：MAJOR（breaking）、MINOR（向下相容新功能）、PATCH（bug fix）。
- Breaking change 包含：移除 public method、改 method 參數或回傳型別、改 constructor、移除公開 DTO 欄位、改 exception 行為、**改預設 configuration、改 starter 的 Bean 建立條件**（後兩項即使 Java API 沒變也會破壞 Spring Boot 專案行為）。
- Deprecation：`@Deprecated(since = "x", forRemoval = true)`，至少提前一個 minor release 通知，major 版才移除，重大變更附 Migration Guide。
- 支援政策：明確列出支援的 Java 與 Spring Boot 版本；維護目前主要版本；security fix 優先；EOL 要公告與停止維護日期。
- CI 要測試明確的最低支援版本與目前標準版本，不要只宣稱「支援所有 x.y」。
- 所有模組的 `maven.compiler.release` 保持一致。

### 建議補上的 repo 文件
`README.md`、`CONTRIBUTING.md`、`CHANGELOG.md`、`RELEASE.md`、`VERSIONING.md`、`COMPATIBILITY.md`、`ARCHITECTURE.md`、`docs/`（getting-started、module-catalog、dependency-management、spring-boot-integration、configuration-reference、migration-guides、ADR）。另建議做 **SDK Catalog**（各模組用途、Java 版本、是否有 Spring Boot starter、設定與範例）。

### 其他工程規範
Spotless + Checkstyle、JaCoCo、OWASP Dependency-Check、japicmp / Revapi、ArchUnit、README + Javadoc、CHANGELOG。

### 實施階段
1. Platform Foundation：Nexus、monorepo、Parent/BOM、Azure Pipeline、Release 流程、CONTRIBUTING/RELEASE。
2. Core SDK：core、logging、web、validation、starters。
3. Infrastructure SDK：security、mongodb、nats、http-client、observability。
4. Governance：ArchUnit、API 相容性、SDK Catalog、Release Notes 自動化、依賴安全掃描。

## 9. HTTP Client 設計（第一個要做的模組）

### 9.1 技術基線（對話最終結論）
Java 21、Spring Boot 4.2.0、Maven、Nexus 3、Azure DevOps。對話中途 Java 17 → 21，Spring Boot 3 → 4.2.0。

### 9.2 模組拆分
- `sdk-http-client`：純 Java library，不依賴 Spring。
- `sdk-http-client-spring-boot-starter`：Spring Boot 4.2.0 整合（AutoConfiguration、Properties、Bean 覆寫）。

### 9.3 底層引擎比較（ChatGPT）
| 選項 | 優點 | 考量 |
|---|---|---|
| JDK HttpClient | Java 內建、依賴少 | 連線池與進階連線管理控制較有限 |
| Apache HttpClient 5 | 連線池、Timeout、TLS、Proxy 成熟 | 多一個第三方依賴 |
| OkHttp | API 簡潔、連線管理成熟 | 另一套依賴 |

ChatGPT 偏向 **Apache HttpClient 5**。另提到 Spring `RestClient`，整合自然但純 Java 專案無法使用。

### 9.4 功能分級
- **P0**：GET/POST/PUT/PATCH/DELETE、Header、Query（含同名多值）、Body（String/byte[]/JSON object）、Response（String/byte[]/DTO）、共用連線池、Connection/Response/Connection-request Timeout、統一錯誤處理、Logging（method、URL、status、耗時）、Interceptor。
- **P1**：Proxy、TLS/自訂 TrustStore、Basic/Bearer 認證、Request ID/Correlation ID、Retry policy、自訂 SSLContext、Multipart。
- **P2**：Async、Circuit Breaker、Rate Limiting、Micrometer、Distributed Tracing。
- 只做同步；Retry 預設不開（POST/PATCH 非冪等會有重複交易風險）。

### 9.5 對外 API 雛形
```java
public interface HttpClient {
    <T> HttpResponse<T> get(String url, Class<T> responseType);
    <T> HttpResponse<T> post(String url, Object body, Class<T> responseType);
    <T> HttpResponse<T> put(String url, Object body, Class<T> responseType);
    <T> HttpResponse<T> patch(String url, Object body, Class<T> responseType);
    HttpResponse<Void> delete(String url);
}

public record HttpResponse<T>(int statusCode, Map<String, List<String>> headers, T body) {}
```
- 使用者不直接接觸底層引擎的類別。
- 正式版加 `HttpRequest` builder，避免方法參數持續增加。
- 兩種風格：**A 低階通用**（`httpClient.execute(request)`，第一版採用）；**B 高階 REST client**（類似 Feign，之後基於 A 建立）。不要讓底層 SDK 與特定服務 API client 耦合。

### 9.6 錯誤處理
- 2xx：正常回傳。
- 非 2xx：拋 `HttpStatusException`，保留 status、headers、**response body**（內部 API 常用 body 傳錯誤碼）。
- 連線失敗、Timeout、DNS：拋 `HttpClientException` 或子類別（如 `HttpTimeoutException`）。
- 不要把錯誤轉成 null，也不要吞掉 exception。

### 9.7 Spring Boot Starter
- 設定範例：
```yaml
company:
  sdk:
    http-client:
      enabled: true
      connect-timeout: 3s
      response-timeout: 10s
      connection-request-timeout: 2s
      max-connections: 200
      max-connections-per-route: 50
      logging:
        enabled: true
```
- `@ConfigurationProperties(prefix = "company.sdk.http-client")` 的 `HttpClientProperties`。
- `@AutoConfiguration` + `@EnableConfigurationProperties` + `@Bean @ConditionalOnMissingBean(HttpClient.class)`，讓專案可覆寫。
- 以 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 註冊。
- ObjectMapper 要可注入或自訂，不寫死序列化方式。
- 第三方版本（HttpClient、Jackson）由 Parent/BOM 統一管理。

### 9.8 建議實作順序
1. 定義 interface、Request、Response、Exception
2. 底層 adapter（連線池、timeout、method、header、body）
3. JSON 序列化
4. Interceptor 與 Logging
5. Spring Boot Starter
6. 測試與文件（WireMock：status、timeout、connection error、JSON、header）

## 10. 對話中值得再查證的說法

- 「Spring Boot 4.2.0 需要 Spring Framework 7.1+」是 ChatGPT 引用的說法，未經驗證。
- 對話中途曾寫 `Java 17` 與 `Boot 3` 的範例與命名（如 `sdk-logging-spring-boot-3-starter`），最終基線已改為 Java 21 + Boot 4.2.0，這些範例需相應調整。
- Azure Pipeline YAML 與 POM 範例是起點，Spring Boot 版本號、plugin 版本、Nexus URL 都是占位值，需換成實際值。
- 對話結尾提供的後續選項：擴充 SDK Catalog、深入 Release Pipeline 改進、模組間依賴規範的 ArchUnit 測試案例。
