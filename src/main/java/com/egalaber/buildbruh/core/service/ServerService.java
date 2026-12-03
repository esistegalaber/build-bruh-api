package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.fault.DataNotFoundException;
import com.egalaber.buildbruh.api.model.IServer;
import com.egalaber.buildbruh.core.domain.Server;
import com.egalaber.buildbruh.core.mapping.ServerMapper;
import com.egalaber.buildbruh.core.repository.ServerRepository;
import com.egalaber.buildbruh.core.repository.ServerSpecs;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class ServerService {
    private final ServerRepository serverRepository;

    public ServerService(ServerRepository serverRepository) {
        this.serverRepository = serverRepository;
    }

    public List<IServer> all() {
        return StreamSupport.stream(serverRepository.findAll(Sort.by("id")).spliterator(), false)
                .map(ServerMapper::toApi)
                .toList();
    }

    public Optional<Server> byName(String serverName) {
        return serverRepository.findOne(ServerSpecs.byName(serverName));
    }

    public Server findOrCreate(String serverName) {
        Optional<Server> theServer = byName(serverName);
        return theServer.orElseGet(() -> newServer(serverName));
    }

    private Server newServer(String serverName) {
        Server newServer = new Server();
        newServer.setName(serverName);
        return serverRepository.save(newServer);
    }

    public IServer updateServerDetails(IServer server) {
        Server theServer = serverRepository
                .findById(server.id())
                .orElseThrow(() -> new DataNotFoundException("No server found for id='" + server.id() + "'"));
        theServer.setNickName(server.nickName());
        theServer.setDescription(server.description());
        return ServerMapper.toApi(serverRepository.save(theServer));
    }
}
