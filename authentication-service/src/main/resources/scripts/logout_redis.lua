-- Author: pepega
-- Description: Make a script for making redis delete refresh token and add access token to a backlist

local refreshKey = KEYS[1]
local backlistKey = KEYS[2]
local ttl = tonumber(ARGV[2])

if refreshKey ~= nil and refreshKey ~= "" then
    redis.call("DEL", refreshKey)
end

if backlistKey ~= nil and backlistKey ~= "" and ttl ~= nil and ttl >0 and jti ~= nil and jti ~= "" then
    redis.call("SET", backlistKey, "1", "PX", ttl)
end

return 1