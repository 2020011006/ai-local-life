-- Roll back a successful reservation only when message publication failed.
if redis.call('srem', KEYS[2], ARGV[1]) == 1 then
    redis.call('hincrby', KEYS[1], 'stock', 1)
    return 1
end
return 0

