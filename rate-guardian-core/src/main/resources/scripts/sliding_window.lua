local key = KEYS[1]
local allowedKey = KEYS[2]
local blockedKey = KEYS[3]
local blockedKeysKey = KEYS[4]
local now = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local limit = tonumber(ARGV[3])
local member = ARGV[4]

local currentWindow = math.floor(now / window)
local previousWindow = currentWindow - 1
local elapsed = now - (currentWindow * window)
local previousWeight = (window - elapsed) / window

local currentKey = key .. ':' .. currentWindow
local previousKey = key .. ':' .. previousWindow

local currentCount = tonumber(redis.call('GET', currentKey) or '0')
local previousCount = tonumber(redis.call('GET', previousKey) or '0')

local weighted = (previousCount * previousWeight) + currentCount

if weighted >= limit then
    redis.call('INCR', blockedKey)
    redis.call('ZINCRBY', blockedKeysKey, 1, member)
    return {0, 0, window - elapsed}
end

local newCount = redis.call('INCR', currentKey)
if newCount == 1 then
    redis.call('PEXPIRE', currentKey, window * 2)
end

redis.call('INCR', allowedKey)

local remaining = math.floor(limit - weighted - 1)
if remaining < 0 then
    remaining = 0
end

return {1, remaining, 0}
