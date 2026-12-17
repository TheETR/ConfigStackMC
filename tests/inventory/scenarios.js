// Moves items around on a real server the way a player's game does, then checks two things:
//   1. no item appeared or disappeared (the server's own count, read with /clear ... 0), and
//   2. what the player's game shows matches the server once the click is done.
// The client here is mineflayer. Like a vanilla game it predicts clicks with the vanilla stack
// sizes, so it disagrees with the server exactly where ConfigStackMC changed a size.
//
// Usage: node scenarios.js   (env: SERVER_VERSION, CLIENT_VERSION, MC_PORT, RCON_PORT, RCON_PASSWORD)

const mineflayer = require('mineflayer')
const { Rcon } = require('rcon-client')

const SERVER_VERSION = process.env.SERVER_VERSION
const CLIENT_VERSION = process.env.CLIENT_VERSION || SERVER_VERSION
const NAME = 'Tester'
const results = []

const parts = v => v.split('.').map(Number).concat([0, 0, 0]).slice(0, 3)
const atLeast = v => {
  const a = parts(SERVER_VERSION); const b = parts(v)
  for (let i = 0; i < 3; i++) if (a[i] !== b[i]) return a[i] > b[i]
  return true
}
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms))

// Some servers open RCON a moment after they say Done, so the first tries may be refused or reset.
async function connectRcon () {
  for (let attempt = 1; ; attempt++) {
    const rcon = new Rcon({ host: '127.0.0.1', port: Number(process.env.RCON_PORT || 25575), password: process.env.RCON_PASSWORD })
    rcon.on('error', error => console.error(`RCON error: ${error.message}`))
    try {
      await rcon.connect()
      return rcon
    } catch (error) {
      if (attempt >= 20) { console.error(`RCON never answered: ${error.message}`); process.exit(3) }
      console.log(`RCON is not ready yet (${error.message}), trying again`)
      await sleep(3000)
    }
  }
}

// /configstack is the main command and /cs and /stacks must answer the same way. The old name /stackconfig is gone.
async function checkCommands (cmd) {
  for (const name of ['configstack', 'cs', 'stacks']) {
    const answer = await cmd(`${name} info minecraft:ender_pearl`)
    const ok = /Configured stack size/.test(answer) && /64/.test(answer)
    const result = { name: `/${name} info answers`, ok, detail: answer.replace(/\s+/g, ' ').slice(0, 200) }
    results.push(result)
    console.log(`${ok ? 'PASS' : 'FAIL'} ${result.name}: ${result.detail}`)
  }
  const old = await cmd('stackconfig info minecraft:ender_pearl')
  const gone = { name: '/stackconfig no longer exists', ok: !/Configured stack size/.test(old), detail: old.replace(/\s+/g, ' ').slice(0, 200) }
  results.push(gone)
  console.log(`${gone.ok ? 'PASS' : 'FAIL'} ${gone.name}: ${gone.detail}`)
}


// The config asks for snowball: 1000. Paper and Spigot lower that to what the game can save and send
// (99 from 1.20.5, 127 before); the Fabric mod keeps 1000.
const SERVER_KIND = process.env.SERVER_KIND || 'paper'
const bigLimit = () => SERVER_KIND === 'fabric' ? 1000 : (atLeast('1.20.5') ? 99 : 127)
async function checkLimits (cmd) {
  const answer = await cmd('configstack info minecraft:snowball')
  const match = answer.match(/Configured stack size: (\d+)/)
  const ok = !!match && Number(match[1]) === bigLimit()
  const result = { name: `snowball: 1000 becomes ${bigLimit()}`, ok, detail: answer.replace(/\s+/g, ' ').slice(0, 200) }
  results.push(result)
  console.log(`${ok ? 'PASS' : 'FAIL'} ${result.name}: ${result.detail}`)
}

// The in-game tools: /cs set, reset, undo and limit change the config file and apply at once.
async function checkTools (cmd) {
  const configured = async item => {
    const match = (await cmd(`cs info minecraft:${item}`)).match(/Configured stack size: (\d+|not configured)/)
    return match ? match[1] : 'no answer'
  }
  const steps = [
    ['cs set minecraft:egg 32', 'egg', '32'],
    ['cs set egg +4', 'egg', '36'],
    ['cs undo', 'egg', '32'],
    ['cs reset egg', 'egg', 'not configured'],
    ['cs set category potions 8', 'potion', '8'],
    ['cs reset category potions', 'potion', 'not configured']
  ]
  for (const [command, item, wanted] of steps) {
    const answer = await cmd(command)
    const got = await configured(item)
    const ok = got === wanted
    results.push({ name: `/${command} gives ${item} ${wanted}`, ok, detail: `${got}; ${answer.replace(/\s+/g, ' ').slice(0, 160)}` })
    console.log(`${ok ? 'PASS' : 'FAIL'} /${command}: ${item} is ${got}, expected ${wanted}`)
  }
  const tooBig = await cmd('cs set minecraft:egg 5000000')
  const refused = /from 1 to/.test(tooBig) && (await configured('egg')) === 'not configured'
  results.push({ name: '/cs set refuses sizes above the limit', ok: refused, detail: tooBig.replace(/\s+/g, ' ').slice(0, 200) })
  console.log(`${refused ? 'PASS' : 'FAIL'} /cs set refuses sizes above the limit: ${tooBig.replace(/\s+/g, ' ').slice(0, 200)}`)
}


async function main () {
  const rcon = await connectRcon()
  const cmd = text => rcon.send(text)
  // Slimes still spawn in flat worlds on some versions and kill the test player; peaceful stops that.
  await cmd('difficulty peaceful')

  // The client library does not speak every new version right away. Then only check that the
  // server runs with the mod and that its command answers.
  if (!require('minecraft-protocol').supportedVersions.includes(CLIENT_VERSION) && !require('minecraft-data')(CLIENT_VERSION)) {
    await checkCommands(cmd)
    await checkLimits(cmd)
    await checkTools(cmd)
    const ok = results.every(r => r.ok)
    require('fs').writeFileSync('results.json', JSON.stringify({ server: SERVER_VERSION, client: CLIENT_VERSION, results }, null, 2))
    await rcon.end()
    process.exit(ok ? 0 : 1)
    process.exit(ok ? 0 : 1)
  }

  const bot = mineflayer.createBot({ host: '127.0.0.1', port: Number(process.env.MC_PORT || 25565), username: NAME, version: CLIENT_VERSION, auth: 'offline' })
  bot.on('kicked', reason => console.log('kicked:', JSON.stringify(reason)))
  bot.on('error', error => console.log('bot error:', error.message))
  await new Promise((resolve, reject) => { bot.once('spawn', resolve); setTimeout(() => reject(new Error('the client did not join within 60 s')), 60000) })
  const Item = require('prismarine-item')(bot.registry)

  // Window click packets the client library cannot predict (drag and double click) are written by hand.
  let stateId = -1
  for (const name of ['window_items', 'set_slot']) bot._client.on(name, p => { if (p.stateId !== undefined) stateId = p.stateId })
  // Like the vanilla game, take the cursor from the server's updates (the client library ignores them).
  const cursorWindow = id => id === 0 || !bot.currentWindow ? bot.inventory : bot.currentWindow
  bot._client.on('set_slot', p => { if (p.windowId === -1 && p.slot === -1) cursorWindow(0).selectedItem = Item.fromNotch(p.item) })
  bot._client.on('window_items', p => { if (p.carriedItem !== undefined) cursorWindow(p.windowId).selectedItem = Item.fromNotch(p.carriedItem) })
  bot._client.on('set_cursor_item', p => { cursorWindow(0).selectedItem = Item.fromNotch(p.contents) })
  let action = 20000
  function rawClick (slot, mouseButton, mode) {
    const windowId = (bot.currentWindow || bot.inventory).id
    if (bot.supportFeature('stateIdUsed')) {
      bot._client.write('window_click', { windowId, stateId, slot, mouseButton, mode, changedSlots: [], cursorItem: Item.toNotch(null) })
    } else {
      bot._client.write('window_click', { windowId, slot, mouseButton, action: action++, mode, item: Item.toNotch(null) })
    }
  }
  // A server that disagrees with the client's guess rejects it and sends the real state, which is
  // exactly what is being tested, so a rejected or unanswered click is not an error here.
  const click = async (slot, button = 0, mode = 0) => {
    try {
      await bot.clickWindow(slot, button, mode)
    } catch (error) {
      if (!/rejected transaction|didn't respond/.test(error.message)) throw error
    }
    await sleep(150)
  }
  // From 1.20.5 the size travels with each item. Items handed out here already carry it, the way the
  // plugin marks them the first time they are touched.
  const SIZES = { ender_pearl: 64, diamond_sword: 16, writable_book: 16, enchanted_book: 16 }
  const stackOf = (item, more = '') => {
    if (!atLeast('1.20.5')) return `minecraft:${item}${more ? `{${more}}` : ''}`
    const parts = []
    if (SIZES[item]) parts.push(`minecraft:max_stack_size=${SIZES[item]}`)
    if (more) parts.push(more)
    return `minecraft:${item}${parts.length ? `[${parts.join(',')}]` : ''}`
  }

  const id = item => `minecraft:${item}`
  async function serverCount (item) {
    const reply = await cmd(`clear ${NAME} ${id(item)} 0`)
    const match = reply.match(/(\d+)/)
    return match ? Number(match[1]) : 0
  }
  function clientCount (item, window = bot.inventory) {
    let total = 0
    for (const stack of window.slots) if (stack && stack.name === item) total += stack.count
    if (window.selectedItem && window.selectedItem.name === item) total += window.selectedItem.count
    return total
  }
  const settle = () => sleep(700)
  async function reset () {
    if (bot.currentWindow) bot.closeWindow(bot.currentWindow)
    await cmd(`clear ${NAME}`)
    await cmd('kill @e[type=item]')
    await settle()
    bot.inventory.selectedItem = null
  }
  const give = (item, count) => cmd(`give ${NAME} ${stackOf(item)} ${count}`)
  const slotOf = (item, from = 9) => bot.inventory.slots.findIndex((s, i) => i >= from && s && s.name === item)
  const pickupDropped = async () => { await cmd(`tp @e[type=item] ${NAME}`); await sleep(3000) }
  function setItem (pos, slot, item, count) {
    const where = `${pos.x} ${pos.y} ${pos.z}`
    return atLeast('1.17')
      ? cmd(`item replace block ${where} container.${slot} with ${stackOf(item)} ${count}`)
      : cmd(`replaceitem block ${where} container.${slot} ${stackOf(item)} ${count}`)
  }

  async function scenario (name, item, expected, body) {
    if (process.env.SKIP_BLOCK_WINDOWS && /chest|hopper|anvil/i.test(name)) {
      results.push({ name, ok: true, skipped: true, detail: 'skipped: the test client cannot open block windows through ViaVersion' })
      console.log(`SKIP ${name}`)
      return
    }
    let detail = ''
    let ok = false
    try {
      await reset()
      const extra = await body()
      if (bot.currentWindow) bot.closeWindow(bot.currentWindow)
      await settle()
      const server = await serverCount(item)
      const client = clientCount(item)
      ok = server === expected && client === server && extra !== false && !(typeof extra === 'string' && extra.startsWith('FAIL'))
      detail = `server ${server}, expected ${expected}, client shows ${client}` + (typeof extra === 'string' ? `; ${extra}` : '')
    } catch (error) {
      detail = `error: ${error.message}`
    }
    results.push({ name, ok, detail })
    console.log(`${ok ? 'PASS' : 'FAIL'} ${name}: ${detail}`)
  }

  // Through ViaVersion the client library cannot always read the world, so a container is opened
  // with a stand-in for the block when needed; the server only needs its position.
  const Block = require('prismarine-block')(bot.registry)
  const blockAt = (pos, name) => {
    const real = bot.blockAt(pos)
    if (real && real.name === name) return real
    const block = new Block(bot.registry.blocksByName[name].id, 0, 0)
    block.position = pos
    return block
  }
  const base = bot.entity.position.floored()
  const at = (dx, dy, dz) => base.offset(dx, dy, dz)
  await cmd(`gamemode survival ${NAME}`)
  await cmd('gamerule doTileDrops true')
  await checkCommands(cmd)
  await checkLimits(cmd)
  await checkTools(cmd)

  // A big stack: the server must keep every snowball, and on Fabric they must sit in one slot.
  {
    let ok = false
    let detail = ''
    try {
      await reset()
      await give('snowball', 200); await settle()
      const total = await serverCount('snowball')
      const data = await cmd(`data get entity ${NAME} Inventory[0]`)
      const match = data.match(/[Cc]ount: (\d+)/)
      const first = match ? Number(match[1]) : 0
      const wanted = Math.min(200, bigLimit())
      ok = total === 200 && (SERVER_KIND === 'fabric' ? first === wanted : first >= 1 && first <= wanted)
      detail = `server ${total} snowballs, first stack ${first}, expected ${SERVER_KIND === 'fabric' ? wanted : `at most ${wanted}`}`
    } catch (error) {
      detail = `error: ${error.message}`
    }
    results.push({ name: 'Give 200 snowballs (big stack)', ok, detail })
    console.log(`${ok ? 'PASS' : 'FAIL'} Give 200 snowballs (big stack): ${detail}`)
  }


  // The settings panel: an ordinary chest whose clicks change stack sizes, with nothing in the player's game.
  {
    let ok = false
    let detail = ''
    try {
      await reset()
      await cmd(`op ${NAME}`)
      await cmd(`give ${NAME} minecraft:egg 1`); await settle()
      const opened = new Promise((resolve, reject) => { bot.once('windowOpen', resolve); setTimeout(() => reject(new Error('the panel did not open within 10 s')), 10000) })
      bot.chat('/cs menu')
      const window = await opened
      await sleep(500)
      const configuredEgg = async () => ((await cmd('cs info minecraft:egg')).match(/Configured stack size: (\d+|not configured)/) || [])[1]
      const own = window.slots.findIndex((s, i) => i >= window.inventoryStart && s && s.name === 'egg')
      await click(own); await sleep(500)
      const afterAdd = await configuredEgg()
      const icon = window.slots.findIndex((s, i) => i < window.inventoryStart && s && s.name === 'egg')
      await click(icon); await sleep(500)
      const afterClick = await configuredEgg()
      rawClick(icon, 0, 4); await sleep(700)
      const afterDrop = await configuredEgg()
      const eggs = await serverCount('egg')
      bot.closeWindow(window); await settle()
      ok = afterAdd === '16' && afterClick === '17' && afterDrop === 'not configured' && eggs === 1
      detail = `slots ${window.slots.length}, add: ${afterAdd}, left click: ${afterClick}, Q: ${afterDrop}, eggs kept: ${eggs}`
    } catch (error) {
      detail = `error: ${error.message}`
    }
    await cmd('cs reset minecraft:egg')
    await cmd(`deop ${NAME}`)
    results.push({ name: 'Settings panel changes sizes with clicks', ok, detail })
    console.log(`${ok ? 'PASS' : 'FAIL'} Settings panel changes sizes with clicks: ${detail}`)
  }

  await scenario('Pick up a 64 stack and drop it on a small stack (cursor merge)', 'ender_pearl', 70, async () => {
    await give('ender_pearl', 64); await give('ender_pearl', 6); await settle()
    const full = bot.inventory.slots.findIndex((s, i) => i >= 9 && s && s.name === 'ender_pearl' && s.count === 64)
    const small = bot.inventory.slots.findIndex((s, i) => i >= 9 && s && s.name === 'ender_pearl' && s.count === 6)
    await click(full); await click(small); await click(full)
  })

  await scenario('Right-click split and place one by one', 'ender_pearl', 64, async () => {
    await give('ender_pearl', 64); await settle()
    const slot = slotOf('ender_pearl')
    await click(slot, 1)
    for (const target of [9, 10, 11]) if (target !== slot) await click(target, 1)
    await click(slot, 0)
  })

  await scenario('Shift-click between hotbar and inventory', 'ender_pearl', 128, async () => {
    await give('ender_pearl', 128); await settle()
    await click(slotOf('ender_pearl'), 0, 1)
    await click(slotOf('ender_pearl'), 0, 1)
  })

  await scenario('Number key swap', 'ender_pearl', 50, async () => {
    await give('ender_pearl', 50); await settle()
    await click(slotOf('ender_pearl'), 4, 2)
  })

  await scenario('Drag a 64 stack across three slots', 'ender_pearl', 64, async () => {
    await give('ender_pearl', 64); await settle()
    const slot = slotOf('ender_pearl')
    await click(slot)
    rawClick(-999, 0, 5)
    for (const target of [20, 21, 22]) rawClick(target, 1, 5)
    rawClick(-999, 2, 5)
    await settle()
    const left = bot.inventory.selectedItem
    if (left) await click(slot)
  })

  await scenario('Double click collects every stack onto the cursor', 'ender_pearl', 100, async () => {
    await give('ender_pearl', 40); await settle()
    await click(slotOf('ender_pearl'), 1) // half on the cursor
    await click(20, 1); await click(21, 1); await click(22, 1)
    await settle()
    const slot = slotOf('ender_pearl')
    await give('ender_pearl', 60); await settle()
    await click(slot)
    rawClick(slot, 0, 6)
    await settle()
    if (bot.inventory.selectedItem) await click(30)
  })

  await scenario('Drop one and drop a stack with Q, then pick them up', 'ender_pearl', 64, async () => {
    await give('ender_pearl', 64); await settle()
    const slot = slotOf('ender_pearl')
    await click(slot, 0, 4)
    await click(slot, 1, 4)
    await pickupDropped()
  })

  await scenario('Throw the cursor stack out of the window, then pick it up', 'ender_pearl', 64, async () => {
    await give('ender_pearl', 64); await settle()
    await click(slotOf('ender_pearl'))
    await click(-999, 0)
    await pickupDropped()
  })

  await scenario('Close the inventory with a stack on the cursor', 'ender_pearl', 64, async () => {
    await give('ender_pearl', 64); await settle()
    await click(slotOf('ender_pearl'))
    bot._client.write('close_window', { windowId: 0 })
    bot.inventory.selectedItem = null // the vanilla game empties its cursor when it closes the inventory
    await settle()
    await pickupDropped() // before 1.17 the game drops the cursor stack on the ground instead
  })

  await scenario('Shift-click three 64 stacks out of a chest', 'ender_pearl', 192, async () => {
    const chest = at(2, 0, 0)
    await cmd(`setblock ${chest.x} ${chest.y} ${chest.z} chest`)
    for (const s of [0, 1, 2]) await setItem(chest, s, 'ender_pearl', 64)
    await settle()
    let window = await bot.openContainer(blockAt(chest, 'chest'))
    for (const s of [0, 1, 2]) await click(s, 0, 1)
    bot.closeWindow(window); await settle()
    window = await bot.openContainer(blockAt(chest, 'chest'))
    const leftInChest = clientCount('ender_pearl', { slots: window.slots.slice(0, window.inventoryStart) })
    bot.closeWindow(window)
    await cmd(`setblock ${chest.x} ${chest.y} ${chest.z} air`)
    return leftInChest === 0 ? 'chest empty after' : `chest still holds ${leftInChest}`
  })

  // A hopper moves 20 pearls into a chest that already holds 60 in one slot: the slot must fill to
  // 64 (the configured size, not the vanilla 16) and nothing may be lost on the way.
  await scenario('Hopper fills a chest past the vanilla size', 'ender_pearl', 0, async () => {
    const source = at(4, 1, 0); const hopper = at(4, 0, 0); const target = at(5, 0, 0)
    await cmd(`setblock ${target.x} ${target.y} ${target.z} chest`)
    await setItem(target, 0, 'ender_pearl', 60)
    await cmd(`setblock ${hopper.x} ${hopper.y} ${hopper.z} hopper[facing=east]`)
    await cmd(`setblock ${source.x} ${source.y} ${source.z} chest`)
    await setItem(source, 0, 'ender_pearl', 20)
    await sleep(14000)
    const window = await bot.openContainer(blockAt(target, 'chest'))
    const slots = window.slots.slice(0, window.inventoryStart)
    const total = clientCount('ender_pearl', { slots })
    const first = slots[0] ? slots[0].count : 0
    bot.closeWindow(window)
    for (const p of [source, hopper, target]) await cmd(`setblock ${p.x} ${p.y} ${p.z} air`)
    await cmd('kill @e[type=item]')
    return total === 80 && first === 64 ? 'chest holds 80, first slot 64' : false
  })

  await scenario('Shift-click a crafting result (writable books, vanilla stack 1)', 'writable_book', 20, async () => {
    await give('book', 20); await give('ink_sac', 20); await give('feather', 20); await settle()
    for (const [item, grid] of [['book', 1], ['ink_sac', 2], ['feather', 3]]) {
      await click(slotOf(item)); await click(grid)
    }
    await settle()
    await click(0, 0, 1)
    await settle()
  })

  // The anvil must give nothing for a stack of items that never stack in vanilla, and still work
  // for a single one. From 1.20.5 the game itself refuses stackable tools, so only books are tested there.
  async function anvilCase (left, right, giveLeft, giveRight) {
    const anvil = at(-2, 0, 0)
    await cmd(`setblock ${anvil.x} ${anvil.y} ${anvil.z} anvil`)
    await giveLeft(); await settle()
    const window = await bot.openBlock(blockAt(anvil, 'anvil'))
    const find = item => window.slots.findIndex((s, i) => i >= window.inventoryStart && s && s.name === item)
    await click(find(left)); await click(0)
    await giveRight(); await settle()
    await click(find(right)); await click(1)
    await settle()
    const stackResult = window.slots[2]
    await click(0); await click(window.inventoryStart + 20)
    await click(window.inventoryStart + 20, 1); await click(0)
    await settle()
    const singleResult = window.slots[2]
    bot.closeWindow(window); await settle()
    await cmd(`setblock ${anvil.x} ${anvil.y} ${anvil.z} air`)
    await pickupDropped()
    return !stackResult && singleResult
      ? 'stack: no result, single item: works'
      : `stack result: ${stackResult ? stackResult.count : 'none'}, single result: ${singleResult ? singleResult.count : 'none'}`
  }

  // The enchantment component lost its "levels" wrapper in 1.21.5.
  const book = atLeast('1.21.5')
    ? stackOf('enchanted_book', 'minecraft:stored_enchantments={"minecraft:sharpness":1}')
    : atLeast('1.20.5')
      ? stackOf('enchanted_book', 'minecraft:stored_enchantments={levels:{"minecraft:sharpness":1}}')
      : stackOf('enchanted_book', 'StoredEnchantments:[{id:"minecraft:sharpness",lvl:1s}]')
  // A stack of swords plus an enchanted book would enchant the whole stack for the price of one.
  // Damaged tools never stack in vanilla, so the test uses new swords. From 1.20.5 on Paper refuses
  // stack sizes above 1 for tools, so there the case only exists before that; the Fabric mod still
  // lets them stack on every version.
  if (!atLeast('1.20.5') || process.env.SERVER_KIND === 'fabric') {
    await scenario('Anvil gives no result for a stack of swords with an enchanted book', 'diamond_sword', 2, async () => {
      const outcome = await anvilCase('diamond_sword', 'enchanted_book',
        () => cmd(`give ${NAME} minecraft:diamond_sword 2`), () => cmd(`give ${NAME} ${book} 1`))
      return outcome.startsWith('stack: no result') ? outcome : `FAIL ${outcome}`
    })
  }

  await scenario('Anvil gives no result for a stack of enchanted books', 'enchanted_book', 3, async () => {
    const outcome = await anvilCase('enchanted_book', 'enchanted_book',
      () => cmd(`give ${NAME} ${book} 2`), () => cmd(`give ${NAME} ${book} 1`))
    return outcome.startsWith('stack: no result') ? outcome : `FAIL ${outcome}`
  })

  bot.quit(); await rcon.end()
  const passed = results.filter(r => r.ok && !r.skipped).length
  const skipped = results.filter(r => r.skipped).length
  console.log(`\n${passed}/${results.length - skipped} passed` + (skipped ? `, ${skipped} skipped` : ''))
  require('fs').writeFileSync('results.json', JSON.stringify({ server: SERVER_VERSION, client: CLIENT_VERSION, results }, null, 2))
  process.exit(passed + skipped === results.length ? 0 : 1)
}

main().catch(error => { console.error(error); process.exit(2) })
