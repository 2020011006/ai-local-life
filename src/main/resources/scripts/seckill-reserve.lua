-- KEYS[1]: voucher hash, KEYS[2]: ordered-user set
-- ARGV[1]: user id, ARGV[2]: current epoch milliseconds
if redis.call('exists', KEYS[1]) == 0 then
    return 3
end

local beginTime = tonumber(redis.call('hget', KEYS[1], 'beginTime'))
local endTime = tonumber(redis.call('hget', KEYS[1], 'endTime'))
local now = tonumber(ARGV[2])
if now < beginTime then
    return 4
end
if now > endTime then
    return 5
end
if redis.call('sismember', KEYS[2], ARGV[1]) == 1 then
    return 2
end

local stock = tonumber(redis.call('hget', KEYS[1], 'stock'))
if not stock or stock <= 0 then
    return 1
end

redis.call('hincrby', KEYS[1], 'stock', -1)
redis.call('sadd', KEYS[2], ARGV[1])
return 0

