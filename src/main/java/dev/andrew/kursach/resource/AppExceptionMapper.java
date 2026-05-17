package dev.andrew.kursach.resource;

import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotAuthorizedException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class AppExceptionMapper implements ExceptionMapper<RuntimeException> {

    @Override
    public Response toResponse(RuntimeException ex) {
        if (ex instanceof NotFoundException) {
            return Response.status(Response.Status.NOT_FOUND)
                .entity(new ErrorBody(ex.getMessage()))
                .build();
        }
        if (ex instanceof ForbiddenException) {
            return Response.status(Response.Status.FORBIDDEN)
                .entity(new ErrorBody(ex.getMessage()))
                .build();
        }
        if (ex instanceof NotAuthorizedException) {
            return Response.status(Response.Status.UNAUTHORIZED)
                .entity(new ErrorBody(ex.getMessage()))
                .build();
        }
        if (ex instanceof IllegalArgumentException) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorBody(ex.getMessage()))
                .build();
        }
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
            .entity(new ErrorBody("Internal server error"))
            .build();
    }

    public record ErrorBody(String error) {}
}
