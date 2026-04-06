box.cfg { listen = 3301 }

local kv = box.schema.space.create('KV', {
    if_not_exists = true,
    format = {
        { name = 'key', type = 'string' },
        { name = 'value', type = 'varbinary', is_nullable = true }
    },
})

kv:create_index('primary', { parts = { 'key' }, type = 'TREE', if_not_exists = true })

box.schema.user.grant('admin', 'read,write,execute', 'universe', nil, { if_not_exists = true })
