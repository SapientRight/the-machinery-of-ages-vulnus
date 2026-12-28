// Test copy only, never in the pack. Drives a check of the settings screen and of an older world. Log lines start with VP.
// kubejs/config/settings_test.json names the part: "old" fills a world with an older version of Vulnus, "new" opens it again,
// changes settings on the real screen and takes pictures in three languages, "pack" does the second half and
// lets a zombie bite, for the wounds of Vulnus and the infection of Outbreak.
const VSShot = Java.loadClass('net.minecraft.client.Screenshot')
const VSModList = Java.loadClass('net.neoforged.neoforge.client.gui.ModListScreen')
const VSButton = Java.loadClass('net.minecraft.client.gui.components.AbstractButton')
const VSSlider = Java.loadClass('net.minecraft.client.gui.components.AbstractSliderButton')
const VSBox = Java.loadClass('net.minecraft.client.gui.components.EditBox')
const VSText = Java.loadClass('net.minecraft.client.resources.language.I18n')
const VSTuning = Java.loadClass('dev.tmoa.health.rules.Tuning')
const VS_KEY = 'tmoa_health.configuration.'
let vsPlan = JsonIO.read('kubejs/config/settings_test.json'), vsSteps = null, vsWait = 0, vsHold = false, vsHealth = 0

function vsSay(text) { console.info('VP ' + text) }
function vsRun(command) { Client.player.connection.sendCommand(command) }
function vsShot(name) { VSShot.grab(Client.gameDirectory, 'vp_' + name + '.png', Client.getMainRenderTarget(), c => {}) }
function vsName(key) { return String(VSText.get(VS_KEY + key)) }
// The way of a player: the Mods menu, this mod, the button Config. KubeJS may not load ModList itself.
function vsOpen() {
  let list = new VSModList(null), config = null
  Client.setScreen(list)
  list.children().forEach(part => {
    if (!part.children) return
    part.children().forEach(row => { if (row.getInfo && String(row.getInfo().getModId()) == 'tmoa_health') list.setSelected(row) })
  })
  let label = String(VSText.get('fml.menu.mods.config'))
  list.children().forEach(w => { if (w instanceof VSButton && String(w.getMessage().getString()) == label) config = w })
  vsSay('CONFIG BUTTON ' + label + ' active ' + (config && config.active))
  config.onPress()
}
function vsBack() { Client.screen.onClose() }
// The buttons of the two files on the first screen.
function vsFile(which) {
  let label = vsName('section.tmoa.health.' + which + '.toml'), done = false, seen = []
  let look = part => {
    if (part instanceof VSButton) {
      let text = String(part.getMessage().getString())
      seen.push(text)
      if (!done && text.indexOf(label) >= 0) { done = true; part.onPress() }
    }
    if (!done && part.children) part.children().forEach(look)
  }
  Client.screen.children().forEach(look)
  vsSay((done ? 'FILE ' : 'NO FILE ') + label + (done ? '' : ' in ' + seen.join(' | ')))
}
// The widget beside the name of this setting.
function vsWidget(key) {
  let label = vsName(key), found = null, seen = []
  Client.screen.children().forEach(list => {
    if (!list.children) return
    list.children().forEach(row => {
      if (!row.children || found) return
      let words = [], widget = null
      row.children().forEach(w => {
        words.push(String(w.getMessage().getString()))
        if (w instanceof VSButton || w instanceof VSSlider || w instanceof VSBox) widget = w
      })
      seen.push(words.join('='))
      if (widget && words.some(w => w == label || w == label + '...')) found = widget
    })
  })
  if (!found) vsSay('NOT FOUND ' + label + ' in ' + seen.join(' | '))
  return found
}
function vsPress(key) { let w = vsWidget(key); if (w) { w.onPress(); vsSay('PRESSED ' + vsName(key) + ' now ' + w.getMessage().getString()) } }
function vsWrite(key, value) { let w = vsWidget(key); if (w) { w.setValue(value); vsSay('WROTE ' + vsName(key) + ' = ' + value) } }
// Enter lets the arrow keys move a slider, as for a player without a mouse.
function vsSlide(key, steps) {
  let w = vsWidget(key)
  if (!w) return
  w.setFocused(true)
  w.keyPressed(257, 0, 0)
  for (let i = 0; i < steps; i++) w.keyPressed(262, 0, 0)
  vsSay('SLID ' + vsName(key) + ' to ' + w.getMessage().getString())
}
function vsNumbers(when) {
  let t = VSTuning.active
  vsSay('RULES ' + when + ': lacerationSeconds ' + t.lacerationSeconds + ', infectionSeconds ' + t.infectionSeconds + ', coughRange ' + t.coughRange)
}
function vsBody() { vsRun('data get entity @s "neoforge:attachments"."tmoa_health:body"') }
function vsLanguage(code) {
  vsHold = true
  Client.getLanguageManager().setSelected(code)
  Client.options.languageCode = code
  Client.reloadResourcePacks().thenRun(() => { vsHold = false })
}
// How much health one cut takes in ten seconds.
function vsBleed(name) {
  return [[20, () => vsRun('tmoa_health heal @s')], [10, () => vsRun('tmoa_health wound @s chest laceration')],
    [20, () => { vsHealth = Client.player.getHealth() }],
    [200, () => vsSay('BLEEDING ' + name + ': ' + (vsHealth - Client.player.getHealth()).toFixed(2) + ' half hearts in 10 s')],
    [2, () => vsRun('tmoa_health heal @s')]]
}
const VS_START = [[100, () => vsRun('gamerule doDaylightCycle false')], [2, () => vsRun('gamerule doMobSpawning false')],
  [2, () => vsRun('gamerule naturalRegeneration false')], [2, () => vsRun('difficulty normal')], [2, () => vsRun('time set 6000')],
  [2, () => vsRun('fill ~-5 ~-1 ~-5 ~5 ~5 ~5 minecraft:barrier outline')],
  [2, () => vsRun('fill ~-5 ~-1 ~-5 ~5 ~-1 ~5 minecraft:smooth_stone')], [2, () => vsRun('gamemode survival')]]
function vsTour(code) {
  return [[20, () => vsLanguage(code)], [40, vsOpen], [10, () => vsShot('first_' + code)],
    [5, () => vsFile('client')], [10, () => vsShot('client_' + code)], [5, vsBack],
    [5, () => vsFile('server')], [10, () => vsShot('server_' + code)],
    [5, () => vsPress('bleeding')], [10, () => vsShot('bleeding_' + code)], [5, vsBack],
    [5, () => vsPress('illness')], [10, () => vsShot('illness_' + code)], [5, vsBack], [5, vsBack], [5, () => Client.setScreen(null)]]
}
const VS_CHANGE = [[10, () => vsNumbers('before')], [5, () => vsRun('tmoa_health heal @s')],
  [5, () => vsRun('tmoa_health wound @s chest laceration')], [5, () => vsRun('tmoa_health ill @s cold 1')], [40, () => vsShot('screen_before')],
  // What the player sees.
  [5, vsOpen], [10, () => vsFile('client')], [10, () => vsPress('showHearts')], [5, () => vsSlide('iconSize', 200)],
  [5, () => vsShot('client_changed')], [5, vsBack], [5, vsBack], [5, () => Client.setScreen(null)], [30, () => vsShot('screen_after')]]
  .concat(vsBleed('before'), [
    // The rules, while the world is open.
    [5, vsOpen], [10, () => vsFile('server')], [10, () => vsPress('difficulty')], [5, () => vsShot('server_changed')],
    [5, () => vsPress('bleeding')], [10, () => vsWrite('lacerationSeconds', '60')], [5, () => vsShot('bleeding_changed')], [5, vsBack],
    [5, () => vsPress('illness')], [10, () => vsWrite('coughRange', '0')], [5, vsBack], [5, vsBack], [5, vsBack],
    [40, () => { Client.setScreen(null); vsNumbers('after') }]], vsBleed('after'))
const VS_TOURS = vsTour('en_us').concat(vsTour('tr_tr'), vsTour('ru_ru'), [[20, () => vsLanguage('en_us')]])
// One living zombie in the walled room. More health than usual, so that the player outlives a minute of bites.
const VS_ZOMBIE = [[20, () => vsRun('tmoa_health heal @s')], [2, () => vsRun('outbreak cure')],
  [2, () => vsRun('attribute @s minecraft:generic.max_health base set 400')], [2, () => vsRun('effect give @s instant_health 1 10')],
  [20, () => vsRun('outbreak status')], [5, vsBody],
  [5, () => vsRun('summon minecraft:zombie ~2 ~ ~ {PersistenceRequired:1b,Tags:["biter"],ArmorItems:[{},{},{},{id:"minecraft:iron_helmet",count:1}]}')]]
for (let i = 1; i <= 6; i++) {
  VS_ZOMBIE.push([200, () => vsSay('ZOMBIE after ' + i * 10 + ' s, health ' + Client.player.getHealth().toFixed(1))], [2, vsBody],
    [2, () => vsRun('outbreak status')])
}
VS_ZOMBIE.push([5, () => vsShot('zombie')], [5, () => vsRun('kill @e[type=minecraft:zombie]')], [5, () => vsRun('tmoa_health heal @s')],
  [2, () => vsRun('outbreak cure')], [2, () => vsRun('attribute @s minecraft:generic.max_health base set 20')])
const VS_PARTS = {
  old: VS_START.concat([[5, () => vsRun('tmoa_health wound @s left_leg deep_wound')], [2, () => vsRun('tmoa_health wound @s chest bite')],
    [2, () => vsRun('tmoa_health wound @s right_arm fracture')], [2, () => vsRun('tmoa_health ill @s cold 1')],
    [40, vsBody], [20, () => vsNumbers('old')], [5, () => vsRun('save-all flush')]]),
  new: [[100, vsBody], [20, () => vsNumbers('new')], [5, () => vsShot('old_world')]].concat(VS_CHANGE, VS_TOURS),
  pack: VS_START.concat(VS_ZOMBIE, VS_CHANGE, VS_TOURS)
}
ClientEvents.tick(event => {
  if (!Client.player || !Client.level || vsHold) return
  if (!vsSteps) {
    vsSay('PART ' + vsPlan.part + ', Vulnus ' + Platform.mods.get('tmoa_health').version)
    vsSteps = VS_PARTS[vsPlan.part].concat([[60, () => { vsSay('DONE'); Client.stop() }]])
    vsWait = vsSteps[0][0]
  }
  if (!vsSteps.length || --vsWait > 0) return
  let step = vsSteps.shift()
  try { step[1]() } catch (e) { vsSay('ERROR ' + e) }
  if (vsSteps.length) vsWait = vsSteps[0][0]
})
