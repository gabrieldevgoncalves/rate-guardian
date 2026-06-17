local stateKey = KEYS[1]
local now = tonumber(ARGV[1])
local waitDuration = tonumber(ARGV[2])
local permitted = tonumber(ARGV[3])

local state = redis.call('HGET', stateKey, 'state')

if not state then
    redis.call('HSET', stateKey, 'state', 'CLOSED')
    return {1, 0}
end

if state == 'CLOSED' then
    return {1, 0}
end

if state == 'OPEN' then
    local openedAt = tonumber(redis.call('HGET', stateKey, 'openedAt') or '0')
    if now - openedAt >= waitDuration then
        redis.call('HSET', stateKey, 'state', 'HALF_OPEN', 'probes', 1, 'probeSuccesses', 0)
        return {1, 2}
    end
    return {0, 1}
end

if state == 'HALF_OPEN' then
    local probes = tonumber(redis.call('HGET', stateKey, 'probes') or '0')
    if probes < permitted then
        redis.call('HINCRBY', stateKey, 'probes', 1)
        return {1, 2}
    end
    return {0, 2}
end

return {1, 0}
