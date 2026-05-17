package dev.andrew.kursach.resource;

import dev.andrew.kursach.dto.LoginRequest;
import dev.andrew.kursach.dto.RegisterRequest;
import dev.andrew.kursach.dto.TokenResponse;
import dev.andrew.kursach.dto.UserResponse;
import dev.andrew.kursach.entity.User;
import dev.andrew.kursach.service.AuthGuard;
import dev.andrew.kursach.service.AuthService;
import dev.andrew.kursach.service.TokenService;
import dev.andrew.kursach.service.UserService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.UUID;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    AuthService authService;

    @Inject
    TokenService tokenService;

    @Inject
    UserService userService;

    @Inject
    AuthGuard authGuard;

    @POST
    @Path("/register")
    public Response register(@Valid RegisterRequest req) {
        String token = authService.register(req);
        return Response.status(Response.Status.CREATED)
            .entity(new TokenResponse(token))
            .build();
    }

    @POST
    @Path("/login")
    public Response login(@Valid LoginRequest req) {
        String token = authService.login(req);
        return Response.ok(new TokenResponse(token)).build();
    }

    @POST
    @Path("/logout")
    public Response logout(@HeaderParam("Authorization") String authHeader) {
        String token = authGuard.extractToken(authHeader);
        authService.logout(token);
        return Response.noContent().build();
    }

    @GET
    @Path("/me")
    public Response me(@HeaderParam("Authorization") String authHeader) {
        String token = authGuard.extractToken(authHeader);

        UUID userId = tokenService
            .getUserId(token)
            .orElseThrow(() -> new NotAuthorizedException("Invalid token"));

        User user = userService.findById(userId);
        if (user == null) {
            tokenService.invalidate(token);
            throw new NotAuthorizedException("Session expired");
        }

        return Response.ok(
            new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getAge(),
                user.getRole()
            )
        ).build();
    }
}
