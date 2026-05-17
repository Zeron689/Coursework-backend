package dev.andrew.kursach.resource;

import dev.andrew.kursach.dto.CreateQueueRequest;
import dev.andrew.kursach.dto.PositionResponse;
import dev.andrew.kursach.dto.QueueResponse;
import dev.andrew.kursach.dto.UserResponse;
import dev.andrew.kursach.entity.Queue;
import dev.andrew.kursach.entity.User;
import dev.andrew.kursach.service.AuthGuard;
import dev.andrew.kursach.service.QueueService;
import dev.andrew.kursach.service.UserService;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.UUID;

@Path("/queues")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class QueueResource {

    @Inject
    QueueService queueService;

    @Inject
    AuthGuard authGuard;

    @Inject
    UserService userService;

    @POST
    public Response create(
        @HeaderParam("Authorization") String auth,
        @Valid CreateQueueRequest req
    ) {
        User user = authGuard.requireAdmin(auth); // <-- Только админ
        Queue queue = queueService.createQueue(user.getId(), req.name());
        return Response.status(201).entity(toResponse(queue)).build();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") UUID id) {
        return Response.ok(toResponse(queueService.getQueue(id))).build();
    }

    @POST
    @Path("/{id}/join")
    public Response join(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User user = authGuard.authenticate(auth);
        queueService.validateJoin(id, user.getId());
        queueService.addToQueue(id, user.getId());
        return Response.noContent().build();
    }

    @GET
    @Path("/{id}/position")
    public Response position(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User user = authGuard.authenticate(auth);
        return Response.ok(
            new PositionResponse(queueService.getPosition(id, user.getId()))
        ).build();
    }

    @POST
    @Path("/{id}/next")
    public Response next(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User user = authGuard.authenticate(auth);
        queueService.validateOwner(id, user.getId());
        queueService.removeHead(id);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/{id}/members/{userId}")
    public Response remove(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id,
        @PathParam("userId") UUID userId
    ) {
        User user = authGuard.authenticate(auth);
        queueService.validateOwner(id, user.getId());
        queueService.removeUser(id, userId);
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/close")
    public Response close(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User user = authGuard.authenticate(auth);
        queueService.validateOwner(id, user.getId());
        queueService.closeQueue(id);
        return Response.noContent().build();
    }

    @GET
    public Response list() {
        List<QueueResponse> queues = Queue.<Queue>find("closed", false)
            .list()
            .stream()
            .map(this::toResponse)
            .toList();
        return Response.ok(queues).build();
    }

    @GET
    @Path("/{id}/members")
    public Response members(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User caller = authGuard.authenticate(auth);
        queueService.validateOwner(id, caller.getId());

        List<UserResponse> result = queueService
            .getMemberIds(id)
            .stream()
            .map(uid -> userService.findById(UUID.fromString(uid)))
            .filter(u -> u != null)
            .map(u ->
                new UserResponse(
                    u.getId(),
                    u.getFirstName(),
                    u.getLastName(),
                    u.getEmail(),
                    u.getAge(),
                    u.getRole()
                )
            )
            .toList();

        return Response.ok(result).build();
    }

    @DELETE
    @Path("/{id}/leave")
    public Response leave(
        @HeaderParam("Authorization") String auth,
        @PathParam("id") UUID id
    ) {
        User user = authGuard.authenticate(auth);
        queueService.getPosition(id, user.getId());
        queueService.removeUser(id, user.getId());
        return Response.noContent().build();
    }

    private QueueResponse toResponse(Queue q) {
        return new QueueResponse(
            q.getId(),
            q.getOwnerId(),
            q.getName(),
            q.isClosed(),
            queueService.getSize(q.getId())
        );
    }
}
