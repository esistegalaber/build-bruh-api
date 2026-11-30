package com.egalaber.buildbruh.core.mapping;

import com.egalaber.buildbruh.api.model.IServer;
import com.egalaber.buildbruh.core.domain.Server;

public class ServerMapper {
    private ServerMapper() {
    }

    public static IServer toApi(Server server) {
        return new IServer(server.getId(), server.getName(), server.getNickName(), server.getDescription());
    }
}
