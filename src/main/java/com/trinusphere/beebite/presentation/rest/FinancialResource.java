package com.trinusphere.beebite.presentation.rest;

import com.trinusphere.beebite.application.financial.*;
import com.trinusphere.beebite.application.shared.ResolveAuthorizedStoresUseCase;

import jakarta.annotation.security.RolesAllowed;
import io.quarkus.security.PermissionsAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * REST Resource — Financeiro (/api/v1/financial). Relatórios de faturamento, vendas por produto e formas de pagamento.
 */
@Path("/api/v1/financial")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({ "ADMIN", "GERENTE" })
public class FinancialResource extends BaseResource {

    @Inject
    GetSalesSummaryUseCase getSalesSummaryUseCase;
    @Inject
    GetSalesByProductUseCase getSalesByProductUseCase;
    @Inject
    GetPaymentMethodsReportUseCase getPaymentMethodsReportUseCase;
    @Inject
    ListFinancialRecordsUseCase listFinancialRecordsUseCase;
    @Inject
    ResolveAuthorizedStoresUseCase resolveAuthorizedStoresUseCase;

    @PermissionsAllowed("financeiro")
    @GET
    @Path("/summary")
    public Response getSummary(
            @QueryParam("startDate") long startDate,
            @QueryParam("endDate") long endDate,
            @QueryParam("scope") String scope,
            @QueryParam("storeId") String storeId) {
        var storeIds = resolveAuthorizedStoresUseCase.execute(getUserId(), getStoreId(), scope, storeId);
        return Response.ok(getSalesSummaryUseCase.executeForStores(storeIds, startDate, endDate)).build();
    }

    @PermissionsAllowed("financeiro")
    @GET
    @Path("/sales-by-product")
    public Response getSalesByProduct(
            @QueryParam("startDate") long startDate,
            @QueryParam("endDate") long endDate,
            @QueryParam("scope") String scope,
            @QueryParam("storeId") String storeId) {
        var storeIds = resolveAuthorizedStoresUseCase.execute(getUserId(), getStoreId(), scope, storeId);
        return Response.ok(getSalesByProductUseCase.executeForStores(storeIds, startDate, endDate)).build();
    }

    @PermissionsAllowed("financeiro")
    @GET
    @Path("/payment-methods")
    public Response getPaymentMethods(
            @QueryParam("startDate") long startDate,
            @QueryParam("endDate") long endDate,
            @QueryParam("scope") String scope,
            @QueryParam("storeId") String storeId) {
        var storeIds = resolveAuthorizedStoresUseCase.execute(getUserId(), getStoreId(), scope, storeId);
        return Response.ok(getPaymentMethodsReportUseCase.executeForStores(storeIds, startDate, endDate)).build();
    }

    @PermissionsAllowed("financeiro")
    @GET
    @Path("/records")
    public Response listRecords(@QueryParam("startDate") long startDate, @QueryParam("endDate") long endDate) {
        return Response.ok(listFinancialRecordsUseCase.execute(getStoreId(), startDate, endDate)).build();
    }
}
