# JWT Authentication + Spring Security Complete Notes

## 1. What Happens in JWT Authentication

Flow:

```text
Frontend Login
    ↓
Backend validates username/password
    ↓
Backend generates JWT token
    ↓
Frontend stores token
    ↓
Frontend sends token in every request
    ↓
JWT Filter validates token
    ↓
Spring Security stores Authentication object
    ↓
Controllers access logged-in user
```

---

# 2. JWT Generation

Your JWT utility:

```java
@Component
public class JwtUtil {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {

        this.signingKey =
                Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));

        this.expirationMs = expirationMs;
    }
}
```

---

# 3. Generate JWT Token

```java
public String generateToken(UserDetails userDetails) {

    List<String> roles = userDetails.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toList());

    return Jwts.builder()
            .subject(userDetails.getUsername())
            .claim("roles", roles)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + expirationMs))
            .signWith(signingKey)
            .compact();
}
```

---

# 4. JWT Structure

JWT looks like:

```text
xxxxx.yyyyy.zzzzz
```

Contains:

```json
{
  "sub": "test@gmail.com",
  "roles": ["ROLE_USER"],
  "iat": 1710000000,
  "exp": 1710003600
}
```

---

# 5. Extract Claims

## Extract Username

```java
public String extractUsername(String token) {
    return parseClaims(token).getSubject();
}
```

---

## Extract Roles

```java
@SuppressWarnings("unchecked")
public List<String> extractRoles(String token) {
    return (List<String>) parseClaims(token).get("roles");
}
```

---

## Extract All Claims

Add this:

```java
public Claims extractAllClaims(String token) {
    return parseClaims(token);
}
```

---

# 6. Parsing Claims in Controller

## Example

```java
@PostMapping("/upiID")
public ResponseEntity<?> createUpi(
        @RequestHeader("Authorization") String authHeader
) {

    String token = authHeader.substring(7);

    Claims claims = jwtUtil.extractAllClaims(token);

    String email = claims.getSubject();

    List<String> roles = claims.get("roles", List.class);

    System.out.println(email);
    System.out.println(roles);

    return ResponseEntity.ok("Success");
}
```

---

# 7. Why `substring(7)`?

Authorization header:

```text
Bearer eyJhbGciOi...
```

"Bearer " length is 7.

So:

```java
String token = authHeader.substring(7);
```

removes:

```text
Bearer
```

and keeps only JWT token.

---

# 8. Frontend Flow

## Login

Frontend sends:

```json
{
  "email":"test@gmail.com",
  "password":"123"
}
```

Backend returns:

```json
{
  "token":"eyJhbGciOi..."
}
```

---

# 9. Store Token

Example:

```javascript
localStorage.setItem("token", data.token)
```

---

# 10. Attach Token to Every Request

## Axios

```javascript
axios.get("http://localhost:8080/api/user", {
    headers: {
        Authorization: `Bearer ${token}`
    }
})
```

---

## Fetch

```javascript
fetch("http://localhost:8080/api/user", {
    headers: {
        Authorization: `Bearer ${token}`
    }
})
```

---

# 11. JWT Filter

Typical JWT Filter:

```java
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if(authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        String email = jwtUtil.extractUsername(token);

        if(email != null &&
           SecurityContextHolder.getContext().getAuthentication() == null){

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(email);

            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            SecurityContextHolder.getContext()
                    .setAuthentication(authToken);
        }

        filterChain.doFilter(request, response);
    }
}
```

---

# 12. SecurityContextHolder

Spring Security stores logged-in user here:

```java
SecurityContextHolder.getContext()
```

---

# 13. Authentication Object

```java
Authentication auth =
        SecurityContextHolder.getContext().getAuthentication();
```

Contains:

* principal
* authorities
* details
* credentials

---

# 14. getPrincipal()

## Most Important

```java
auth.getPrincipal()
```

Contains:

* UserDetails object
  OR
* username string

depending on your filter.

---

# 15. Your Error

You got:

```text
ClassCastException:
java.lang.String cannot be cast to User
```

Reason:

You stored String as principal.

Example WRONG:

```java
new UsernamePasswordAuthenticationToken(
    email,
    null,
    authorities
)
```

principal becomes:

```text
"test@gmail.com"
```

Then this fails:

```java
User user = (User) auth.getPrincipal();
```

because String ≠ User.

---

# 16. Correct Way

Store UserDetails object:

```java
UserDetails userDetails =
        userDetailsService.loadUserByUsername(email);

UsernamePasswordAuthenticationToken authToken =
        new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
```

Now:

```java
User user = (User) auth.getPrincipal();
```

works.

---

# 17. getDetails()

```java
auth.getDetails()
```

Usually prints:

```text
WebAuthenticationDetails
```

Example:

```text
WebAuthenticationDetails
[RemoteIpAddress=127.0.0.1, SessionId=null]
```

Contains:

* IP address
* session info

NOT your user object.

---

# 18. getAuthorities()

```java
auth.getAuthorities()
```

Example:

```text
[ROLE_USER]
```

---

# 19. getCredentials()

Usually:

```text
null
```

after authentication.

---

# 20. getName()

```java
auth.getName()
```

Usually returns:

```text
test@gmail.com
```

Very useful.

---

# 21. Better Controller Approach

Instead of manually parsing JWT every controller:

## Better

```java
Authentication auth =
        SecurityContextHolder.getContext().getAuthentication();

String email = auth.getName();
```

Then:

```java
User user = userRepository.findByEmail(email)
        .orElseThrow();
```

---

# 22. Example Controller

```java
@PostMapping("/upiID")
public ResponseEntity<?> createUpi(@RequestBody Upi upi){

    Authentication auth =
            SecurityContextHolder.getContext().getAuthentication();

    String email = auth.getName();

    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("User not found"));

    if(userRepository.existsByUpiId(upi.getUpiId())){
        throw new IllegalArgumentException("UPI ID already exists");
    }

    return ResponseEntity.ok("Success");
}
```

---

# 23. Add Custom Claims

## Generate

```java
.claim("userId", user.getId())
.claim("phone", user.getPhone())
```

---

## Extract

```java
Long userId = claims.get("userId", Long.class);

String phone = claims.get("phone", String.class);
```

---

# 24. Full Request Lifecycle

```text
Frontend Login
    ↓
Backend generates JWT
    ↓
Frontend stores JWT
    ↓
Frontend sends JWT in Authorization header
    ↓
JWT Filter intercepts request
    ↓
Filter validates token
    ↓
Extract email/claims
    ↓
Load user from DB
    ↓
Store Authentication in SecurityContextHolder
    ↓
Controller accesses logged-in user
```
