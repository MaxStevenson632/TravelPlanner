package code.travelplanner.Backend.user.Controller;

import code.travelplanner.Backend.configuration.JwtAuthenticationFilter;
import code.travelplanner.Backend.user.Dto.LoginResponseTokenDto;
import code.travelplanner.Backend.user.Dto.UserLoginDto;
import code.travelplanner.Backend.user.Dto.UserRegisterDto;
import code.travelplanner.Backend.user.Dto.UserSearchDto;
import code.travelplanner.Backend.user.Service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/travelplanner")
public class UserController {

    private final UserService userService;

    @Autowired
    public UserController(UserService userService) {

        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody UserRegisterDto newUserData) {
        try {
            userService.registerNewUser(newUserData);

            // Return a 201 Created status code
            return ResponseEntity.status(HttpStatus.CREATED).body("{\"message\": \"Registration successful!\"}");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> loginUser(@RequestBody UserLoginDto loginUserData) {

        try {
            // Delegate all authentication logic to the service layer
            String token = userService.authenticateUser(loginUserData);
            return ResponseEntity.ok(new LoginResponseTokenDto(token));
        } catch (DisabledException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message",
                    "Please verify your account via email before logging in."));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message",
                    "Invalid email or password."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message",
                    e.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            userService.logoutUser(authHeader.substring(7));
            return ResponseEntity.ok(
                    Map.of("message", "Successfully logged out")
            );
        } catch (JwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message",
                    "Invalid token."));
        } catch (DataAccessException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("message",
                    "Logout could not be completed, please try again."));
        }
    }

    @GetMapping("/users/{tripId}/search")
    public ResponseEntity<List<UserSearchDto>> searchUsers (@RequestParam String query, @PathVariable Long tripId,
                                                            @AuthenticationPrincipal Long requesterId) {

        return ResponseEntity.ok(userService.searchForUser(query, tripId, requesterId));
    }
}
