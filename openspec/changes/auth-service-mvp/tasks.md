## 1. Project Setup

- [x] 1.1 Inicializar projeto Maven com Spring Boot 3, Java 21, e dependências base (spring-boot-starter-web, spring-boot-starter-security, spring-boot-starter-data-jpa, spring-boot-starter-validation)
- [x] 1.2 Adicionar dependências: spring-security-oauth2-resource-server, spring-cloud-starter-vault-config, spring-boot-starter-data-redis, flyway-core, postgresql driver, springdoc-openapi, log4j2, jjwt (ou nimbus-jose-jwt)
- [x] 1.3 Criar estrutura de pacotes hexagonal: domain/ (model, port/in, port/out, service, exception), application/ (dto/request, dto/response, mapper), adapter/ (in/web, out/persistence, out/security, out/cache, out/vault, out/email), config/
- [x] 1.4 Configurar `application.yml` com profiles (dev, prod), Spring Security básico, e configuração do Vault via `bootstrap.yml`
- [x] 1.5 Configurar Log4j2 para output JSON estruturado com campos timestamp, level, traceId, userId

## 2. Docker Compose e Infraestrutura

- [x] 2.1 Criar `Dockerfile` multi-stage (build com Maven + runtime com JRE slim)
- [x] 2.2 Criar `docker-compose.yml` com 4 serviços: app, postgres (16-alpine com healthcheck), redis (7-alpine com healthcheck), vault (dev mode)
- [x] 2.3 Criar `scripts/vault-init.sh` que popula Vault com secrets de dev: credenciais PostgreSQL, par de chaves RSA (RS256), config Redis, config SMTP mock
- [x] 2.4 Criar migrações Flyway: V1__create_users_table.sql, V2__create_refresh_tokens_table.sql, V3__create_password_reset_tokens_table.sql
- [ ] 2.5 Validar que `docker-compose up` sobe o ambiente completo e a app conecta em todos os serviços

## 3. Domain Layer

- [x] 3.1 Criar modelos de domínio: User (com roles enum USER/ADMIN), RefreshToken, PasswordResetToken
- [x] 3.2 Criar portas de entrada (use cases): RegisterUserUseCase, AuthenticateUserUseCase, RefreshTokenUseCase, LogoutUseCase, GetUserProfileUseCase, UpdateUserProfileUseCase, ChangePasswordUseCase, ForgotPasswordUseCase, ResetPasswordUseCase
- [x] 3.3 Criar portas de saída: UserRepositoryPort, RefreshTokenRepositoryPort, PasswordResetTokenRepositoryPort, PasswordEncoderPort, TokenProviderPort, EmailSenderPort, CachePort, SecretManagerPort
- [x] 3.4 Criar exceções de domínio: UserAlreadyExistsException, InvalidCredentialsException, TokenExpiredException, RateLimitExceededException
- [x] 3.5 Implementar RegisterUserService (validações, hash de senha, persistência)
- [x] 3.6 Implementar AuthenticationService (login com validação de credenciais, emissão de tokens)
- [x] 3.7 Implementar TokenService (refresh com rotação, revogação, detecção de reuso)
- [x] 3.8 Implementar PasswordService (change password, forgot password com geração de token, reset password com validação de token)
- [x] 3.9 Implementar UserProfileService (get profile, update profile)

## 4. Adapters de Saída (Persistence)

- [x] 4.1 Criar JPA entities: UserEntity, RefreshTokenEntity, PasswordResetTokenEntity com mapeamento para tabelas Flyway
- [x] 4.2 Criar Spring Data repositories: JpaUserRepository, JpaRefreshTokenRepository, JpaPasswordResetTokenRepository
- [x] 4.3 Implementar adapters de persistência: UserRepositoryAdapter, RefreshTokenRepositoryAdapter, PasswordResetTokenRepositoryAdapter (implementando as portas de saída)

## 5. Adapters de Saída (Security, Cache, Vault, Email)

- [x] 5.1 Implementar JwtTokenProvider (gera JWT com RS256 usando chave RSA do Vault, valida JWT com chave pública)
- [x] 5.2 Implementar BcryptPasswordEncoderAdapter (BCrypt strength 12)
- [x] 5.3 Implementar RedisCacheAdapter (rate limiting sliding window, blacklist de tokens, contadores de falha de login)
- [x] 5.4 Implementar VaultSecretManagerAdapter (leitura de secrets KV v2 via spring-cloud-vault)
- [x] 5.5 Implementar SmtpEmailSenderAdapter (MVP: loga o conteúdo do email em vez de enviar; interface pronta para SMTP real)

## 6. Adapters de Entrada (Web Controllers)

- [x] 6.1 Implementar AuthController: POST /auth/register, POST /auth/login, POST /auth/refresh, POST /auth/logout
- [x] 6.2 Implementar UserProfileController: GET /auth/me, PUT /auth/me
- [x] 6.3 Implementar PasswordController: POST /auth/password/change, POST /auth/password/forgot, POST /auth/password/reset
- [x] 6.4 Implementar GlobalExceptionHandler com mapeamento de exceções de domínio para HTTP status codes e formato de erro padronizado

## 7. Spring Security Configuration

- [x] 7.1 Configurar SecurityConfig: endpoints públicos (/auth/register, /auth/login, /auth/refresh, /auth/password/forgot, /auth/password/reset), endpoints autenticados (demais)
- [x] 7.2 Configurar JWT Resource Server filter para validação de access tokens
- [x] 7.3 Configurar CORS via variáveis de ambiente
- [x] 7.4 Adicionar security headers: X-Content-Type-Options, X-Frame-Options, Strict-Transport-Security

## 8. DTOs, Mappers e OpenAPI

- [x] 8.1 Criar request DTOs: RegisterRequest, LoginRequest, RefreshTokenRequest, ChangePasswordRequest, ForgotPasswordRequest, ResetPasswordRequest, UpdateProfileRequest
- [x] 8.2 Criar response DTOs: AuthResponse (accessToken, refreshToken, expiresIn, tokenType), UserProfileResponse, ErrorResponse
- [x] 8.3 Implementar UserMapper (Entity ↔ Domain ↔ DTO)
- [x] 8.4 Configurar SpringDoc OpenAPI com descrições, exemplos de request/response e códigos de erro para todos os endpoints

## 9. Rate Limiting

- [x] 9.1 Implementar rate limiting no login: máximo 5 tentativas/minuto por IP (sliding window no Redis)
- [x] 9.2 Implementar account lockout: bloqueio de 15 minutos após 5 falhas consecutivas por usuário
- [x] 9.3 Implementar rate limiting no forgot password: máximo 3 requests/hora por email

## 10. Testes

- [x] 10.1 Testes unitários dos domain services (RegisterUserService, AuthenticationService, TokenService, PasswordService) com Mockito
- [x] 10.2 Testes de integração dos adapters de persistência com Testcontainers (PostgreSQL)
- [x] 10.3 Testes de integração do RedisCacheAdapter com Testcontainers (Redis)
- [x] 10.4 Testes de API end-to-end com RestAssured + Testcontainers (todos os 9 endpoints, cenários de sucesso e erro)
- [ ] 10.5 Validar cobertura mínima de 80% nos fluxos críticos

## 11. Observabilidade e Documentação Final

- [x] 11.1 Configurar Actuator health checks para PostgreSQL, Redis e Vault
- [x] 11.2 Configurar métricas básicas via Micrometer (requests/s, latência por endpoint, login failures)
- [ ] 11.3 Verificar que Swagger UI em /swagger-ui.html lista todos os 9 endpoints com documentação completa
- [ ] 11.4 Teste final: docker-compose up do zero, executar todos os fluxos manualmente (register → login → me → refresh → change password → forgot → reset → logout)
