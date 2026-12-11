package com.egalaber.buildbruh.api.v1.impl;

import com.egalaber.buildbruh.api.model.IServer;
import com.egalaber.buildbruh.api.v1.ServersApi;
import com.egalaber.buildbruh.core.service.ServerService;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implements {@link ServersApi}, which is generated from build-bruh-contract ({@code openapi/build-bruh-api.yaml}).
 */
@RestController
@Transactional
public class ServerEndpointImpl implements ServersApi {
    private final ServerService serverService;

    public ServerEndpointImpl(ServerService serverService) {
        this.serverService = serverService;
    }

    @Override
    public List<IServer> listServers() {
        return serverService.all();
    }

    @Override
    public IServer updateServer(IServer server) {
        return serverService.updateServerDetails(server);
    }
}
