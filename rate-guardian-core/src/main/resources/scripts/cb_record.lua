local stateKey = KEYS[1]
local winKey = KEYS[2]
local outcome = ARGV[1]
local windowSize = tonumber(ARGV[2])
local threshold = tonumber(ARGV[3])
local minCalls = tonumber(ARGV[4])
local permitted = tonumber(ARGV[5])
local now = tonumber(ARGV[6])

local state = redis.call('HGET', stateKey, 'state') or 'CLOSED'

if state == 'HALF_OPEN' then
    if outcome == '1' then
        redis.call('HSET', stateKey, 'state', 'OPEN', 'openedAt', now, 'probes', 0, 'probeSuccesses', 0)
        return 1
    end
    local successes = redis.call('HINCRBY', stateKey, 'probeSuccesses', 1)
    if successes >= permitted then
        redis.call('HSET', stateKey, 'state', 'CLOSED', 'probes', 0, 'probeSuccesses', 0, 'failures', 0)
        redis.call('DEL', winKey)
        return 0
    end
    return 2
end

redis.call('LPUSH', winKey, outcome)
local evicted = redis.call('LINDEX', winKey, windowSize)
redis.call('LTRIM', winKey, 0, windowSize - 1)

if outcome == '1' then
    redis.call('HINCRBY', stateKey, 'failures', 1)
end
if evicted == '1' then
    redis.call('HINCRBY', stateKey, 'failures', -1)
end

local total = redis.call('LLEN', winKey)
if total < minCalls then
    return 0
end

local failures = tonumber(redis.call('HGET', stateKey, 'failures') or '0')
local rate = (failures * 100) / total
if rate >= threshold then
    redis.call('HSET', stateKey, 'state', 'OPEN', 'openedAt', now, 'probes', 0, 'probeSuccesses', 0)
    return 1
end

return 0
