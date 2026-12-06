# sdk-bom

Bill of Materials. Import it once and every `com.company.sdk` module in your project gets the same version, so you never write a version number on the individual dependencies.

It only manages versions; it does not pull in any module by itself.

## Usage
```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.company.sdk</groupId>
      <artifactId>sdk-bom</artifactId>
      <version>0.1.0-SNAPSHOT</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <!-- no <version> needed -->
  <dependency><groupId>com.company.sdk</groupId><artifactId>sdk-http-client</artifactId></dependency>
</dependencies>
```

## Managed modules
`sdk-core`, `sdk-http-client`, `sdk-azure-devops`, `sdk-web`, `sdk-http-client-spring-boot-starter`, `sdk-azure-devops-spring-boot-starter`, `sdk-web-spring-boot-starter`.

## For maintainers
When you add a module, add it to this BOM as well (`sdk-bom/pom.xml`).

Back to the [module index](../README.md).
