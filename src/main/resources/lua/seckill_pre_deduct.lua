local stockKey = KEYS[1]
local userKey = KEYS[2]
local requestKey = KEYS[3]

local userId = ARGV[1]
local requestId = ARGV[2]

if redis.call('sismember', userKey, userId) == 1 then
    return 2
end

local stock = tonumber(redis.call('get', stockKey))
if stock == nil or stock <= 0 then
    return 1
end

redis.call('decr', stockKey)
redis.call('sadd', userKey, userId)
redis.call('hset', requestKey, requestId, userId)
return 0
