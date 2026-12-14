# Getting Started

## Runtime configuration setup

The backend now validates required runtime config at startup and fails fast if critical values are missing.

### Required environment variables

- `STAYSMART_SPREADSHEET_ID` - Google Sheets spreadsheet ID
- `STAYSMART_FEEDBACK_DRIVE_FOLDER_ID` - Google Drive folder ID for feedback images
- `STAYSMART_CORS_ALLOWED_ORIGINS` - comma-separated explicit origins (no `*`)

Admin variables are required when running with `prod` profile:

- `STAYSMART_ADMIN_USERNAME` - admin login username
- `STAYSMART_ADMIN_PASSWORD_HASH` - BCrypt hash for admin password

Provide Google credentials with one of:

- `GOOGLE_CREDENTIALS_JSON` (full service account JSON as string), or
- `GOOGLE_APPLICATION_CREDENTIALS` (path), or
- `STAYSMART_GOOGLE_CREDENTIALS_FILE` (path)

Optional:

- `STAYSMART_AUTH_TOKEN_TTL_MINUTES` (default: `120`)
- `STAYSMART_VALIDATE_REQUIRED_CONFIG` (default: `true`, set `false` only for temporary local debugging)

### Generate a BCrypt hash for admin password

Run this in a Java JShell:

```bash
jshell
```

```java
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
System.out.println(new BCryptPasswordEncoder().encode("YourStrongPassword"));
```

Use the printed hash as `STAYSMART_ADMIN_PASSWORD_HASH`.

### Local run example (PowerShell)

```powershell
$env:STAYSMART_ADMIN_USERNAME="admin"
$env:STAYSMART_ADMIN_PASSWORD_HASH="<bcrypt-hash>"
$env:STAYSMART_SPREADSHEET_ID="<sheet-id>"
$env:STAYSMART_FEEDBACK_DRIVE_FOLDER_ID="<drive-folder-id>"
$env:STAYSMART_CORS_ALLOWED_ORIGINS="http://localhost:4200"
$env:GOOGLE_APPLICATION_CREDENTIALS="E:\gcp\staysmart\google-credentials.json"
.\mvnw.cmd spring-boot:run
```

### Reference Documentation
For further reference, please consider the following sections:

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/4.0.3/maven-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/4.0.3/maven-plugin/build-image.html)
* [Spring Web](https://docs.spring.io/spring-boot/4.0.3/reference/web/servlet.html)
* [Spring for GraphQL](https://docs.spring.io/spring-boot/4.0.3/reference/web/spring-graphql.html)
* [Spring Security](https://docs.spring.io/spring-boot/4.0.3/reference/web/spring-security.html)
* [Spring Data JPA](https://docs.spring.io/spring-boot/4.0.3/reference/data/sql.html#data.sql.jpa-and-spring-data)

### Guides
The following guides illustrate how to use some features concretely:

* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)
* [Building a GraphQL service](https://spring.io/guides/gs/graphql-server/)
* [Securing a Web Application](https://spring.io/guides/gs/securing-web/)
* [Spring Boot and OAuth2](https://spring.io/guides/tutorials/spring-boot-oauth2/)
* [Authenticating a User with LDAP](https://spring.io/guides/gs/authenticating-ldap/)
* [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa/)

### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.

