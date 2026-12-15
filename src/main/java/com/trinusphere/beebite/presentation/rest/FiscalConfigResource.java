package com.trinusphere.beebite.presentation.rest;

import com.trinusphere.beebite.application.fiscal.GetStoreFiscalConfigUseCase;
import com.trinusphere.beebite.application.fiscal.SaveStoreFiscalConfigUseCase;
import com.trinusphere.beebite.application.fiscal.dto.StoreFiscalConfigRequest;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/v1/fiscal/config")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({ "ADMIN", "GERENTE" })
public class FiscalConfigResource extends BaseResource {

    @Inject
    GetStoreFiscalConfigUseCase getUseCase;

    @Inject
    SaveStoreFiscalConfigUseCase saveUseCase;

    @GET
    public Response getConfig() {
        return Response.ok(getUseCase.execute(getStoreId())).build();
    }

    @PUT
    public Response saveConfig(StoreFiscalConfigRequest request) {
        return Response.ok(saveUseCase.execute(getStoreId(), request)).build();
    }
}
