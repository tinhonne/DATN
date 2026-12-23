package com.goalguard.backend.chat;

import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.dto.response.chat.ChatResponses.*;
import com.goalguard.backend.service.chat.ChatService.RateResult;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ChatState {
    private final ChatProperties properties;
    private final Map<String, Deque<Instant>> rates = new LinkedHashMap<>(16,0.75f,true);
    private final Object[] locks = new Object[256];

    public ChatState(ChatProperties properties) {
        this.properties = properties;
        for (int i=0; i<locks.length; i++) locks[i] = new Object();
    }

    public Object lock(long userId,String sessionId) {
        return locks[Math.floorMod(java.util.Objects.hash(userId,sessionId),locks.length)];
    }

    public synchronized RateResult checkRate(String key) {
        Instant now = Instant.now();
        prune(now);
        Deque<Instant> queue = rates.computeIfAbsent(key,k->new ArrayDeque<>());
        if (rates.size()>properties.rateCapacity()) rates.remove(rates.keySet().iterator().next());
        if (queue.size()>=properties.rateMaxMessages()) {
            long millis = java.time.Duration.between(now,queue.getFirst().plusSeconds(properties.rateWindowSeconds())).toMillis();
            return new RateResult(0,Math.max(1,(millis+999)/1000));
        }
        queue.addLast(now);
        return new RateResult(properties.rateMaxMessages()-queue.size(),0);
    }

    public synchronized Statistics stats() {
        Instant now=Instant.now();
        prune(now);
        var details=rates.values().stream().map(q->new RateWindowStats(q.size(),q.size()>=properties.rateMaxMessages(),
            q.size()>=properties.rateMaxMessages()?Math.max(1,java.time.Duration.between(now,q.getFirst().plusSeconds(properties.rateWindowSeconds())).toSeconds()):0)).toList();
        return new Statistics(new CacheStats(0,0,List.of()),new RateStats(rates.size(),properties.rateMaxMessages(),details),0);
    }

    private void prune(Instant now) {
        Instant cutoff = now.minusSeconds(properties.rateWindowSeconds());
        rates.values().forEach(q->{while(!q.isEmpty()&&!q.getFirst().isAfter(cutoff))q.removeFirst();});
        rates.values().removeIf(Deque::isEmpty);
    }
}
