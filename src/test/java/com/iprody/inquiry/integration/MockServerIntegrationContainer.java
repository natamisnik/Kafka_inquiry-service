package com.iprody.inquiry.integration;

import org.mockserver.client.MockServerClient;
import org.testcontainers.containers.MockServerContainer;
import org.testcontainers.utility.DockerImageName;

public final class MockServerIntegrationContainer {

    private static final MockServerIntegrationContainer MOCK_SERVER_CONTAINER = new MockServerIntegrationContainer();
    private static MockServerContainer mockServerContainer;

    private static MockServerClient mockServerClient;

    private MockServerIntegrationContainer() {
        mockServerContainer = new MockServerContainer(DockerImageName.parse("mockserver/mockserver:5.15.0"));
        mockServerContainer.start();
        mockServerClient = new MockServerClient(mockServerContainer.getHost(), mockServerContainer.getServerPort());
    }

    public static MockServerIntegrationContainer mockServerIntegrationContainer() {
        return MOCK_SERVER_CONTAINER;
    }

    public MockServerContainer getMockServerContainer() {
        return mockServerContainer;
    }

    public MockServerClient getMockServerClient() {
        return mockServerClient;
    }
}
