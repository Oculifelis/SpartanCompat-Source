// Dev-only check script. Copied into <gameTestDir>/kubejs/server_scripts/ by the runGameTestServer task when
// -PwithKubeJS is set; KubeJsChecks reads the result. KubeJS 6 (1.20.1) has no recipe schemas, so this uses
// replaceInput, a plain shapeless recipe and a tag add.
ServerEvents.recipes(event => {
  event.replaceInput({ id: 'spartan_compat:manasteel_longsword' }, 'spartanweaponry:handle', 'minecraft:blaze_rod')
  event.shapeless('minecraft:diamond', ['spartan_compat:manasteel_dagger']).id('kubejs:sctest_dagger_to_diamond')
})
ServerEvents.tags('item', event => {
  event.add('kubejs_test:marker', 'spartan_compat:manasteel_halberd')
})
