-- Initialize once so an application restart never overwrites already reserved Redis stock.
if redis.call('exists', KEYS[1]) == 1 then
    return 0
end

if #KEYS ~= 1 or #ARGV ~= 3 then
    return redis.error_reply(
        'seckill initialize expects 1 key and 3 args, keys='
        .. #KEYS .. ', args=' .. #ARGV
    )
end

redis.call('HSET', KEYS[1], 'stock', ARGV[1])
redis.call('HSET', KEYS[1], 'beginTime', ARGV[2])
redis.call('HSET', KEYS[1], 'endTime', ARGV[3])

return 1