package com.banco.api;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.Map;

public class Handler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient ddb = DynamoDbClient.create();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent event, Context context) {
        // 1. Obtener el ID del cliente de los parámetros de la URL (?id=1)
        Map<String, String> queryParams = event.getQueryStringParameters();
        String clienteId = (queryParams != null) ? queryParams.get("id") : null;

        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        response.setHeaders(headers);

        if (clienteId == null) {
            return response.withStatusCode(400).withBody("{\"error\": \"ID de cliente es requerido\"}");
        }

        try {
            // 2. Consultar DynamoDB
            Map<String, AttributeValue> keyToGet = new HashMap<>();
            keyToGet.put("ClienteID", AttributeValue.builder().s(clienteId).build());

            var result = ddb.getItem(GetItemRequest.builder()
                    .tableName("ClientesBanco")
                    .key(keyToGet)
                    .build());

            if (result.hasItem()) {
                String nombre = result.item().get("Nombre").s();
                String saldo = result.item().get("Saldo").n();
                return response.withStatusCode(200).withBody("{\"cliente\": \"" + nombre + "\", \"saldo\": " + saldo + "}");
            } else {
                return response.withStatusCode(404).withBody("{\"error\": \"Cliente no encontrado\"}");
            }

        } catch (Exception e) {
            return response.withStatusCode(500).withBody("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
}
