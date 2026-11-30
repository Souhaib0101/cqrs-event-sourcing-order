package net.montaki.orders.common;

import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class Messages {
    private final CommandGateway commands;
    private final QueryGateway queries;

    public Messages(CommandGateway commands, QueryGateway queries) {
        this.commands = commands;
        this.queries = queries;
    }

    public void send(Object command) {
        commands.send(command).orTimeout(12, TimeUnit.SECONDS).join();
    }

    public <T> T query(Object query, Class<T> result) {
        return queries.query(query, result).orTimeout(8, TimeUnit.SECONDS).join();
    }

    public <T> List<T> list(Object query, Class<T> result) {
        return queries.query(query, ResponseTypes.multipleInstancesOf(result)).orTimeout(8, TimeUnit.SECONDS).join();
    }
}
