-- 1. 参数列表
-- 1.1. 优惠券 id
local voucherId = ARGV[1]
-- 1.2. 用户 id
local userId = ARGV[2]
-- 1.3. 订单 id
local orderId = ARGV[3]

-- 2. 数据 key
-- 2.1. 库存 key
local stockKey = 'seckill:stock:' .. voucherId
-- 2.2. 订单 key
local orderKey = 'seckill:order:' .. voucherId

-- 3. 脚本业务
-- 3.1. 判断库存是否存在且充足（防止 key 不存在时 tonumber 返回 nil 报错）
local stock = tonumber(redis.call('get', stockKey))
if (not stock or stock <= 0) then
    return 1
end
-- 3.2. 判断用户是否已下单 SISMEMBER orderKey userId
if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end
-- 3.3. 扣库存 incrby stockKey -1
redis.call('incrby', stockKey, -1)
-- 3.4. 下单（保存用户）sadd orderKey userId
redis.call('sadd', orderKey, userId)
return 0
