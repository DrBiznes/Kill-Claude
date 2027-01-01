/**
 * The guns that are ours from the model to the shot (docs/m1b/gun_rework.md). One folder per gun, which nothing outside it needs to know:
 * {@link com.killclaude.combat.gun.own.OwnGun} is what a gun has to say of itself, {@link com.killclaude.combat.gun.own.OwnGuns} the list.
 * The other classes here are the kit that all of them use. They live inside Iron's Arms' system: it keeps the magazine, the reload and the recoil.
 */
package com.killclaude.combat.gun.own;
