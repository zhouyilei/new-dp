local key = KEYS[1]
local window = tonumber(ARGV[1])   -- 时间窗口（秒）
local limit = tonumber(ARGV[2])    -- 时间窗口内限制次数
local now = tonumber(ARGV[3])      -- 当前时间戳（毫秒）
local member = ARGV[4]             -- 唯一请求标识（防止同毫秒并发冲突）

if not window or not limit or not now or not member then
    return redis.error_reply("Invalid input parameters")
end

local windowMs = window * 1000

-- 移除窗口之外的历史请求记录
redis.call('ZREMRANGEBYSCORE', key, 0, now - windowMs)

-- 统计当前窗口内的请求数
local current = redis.call('ZCARD', key)

if current < limit then
    redis.call('ZADD', key, now, member)
    -- 兜底 TTL（秒，向上取整至少为 1 秒）
    local ttl = math.max(1, math.ceil(window))
    redis.call('EXPIRE', key, ttl)
    return current + 1
else
    return 0
end
