/**
 * Rooms (docs/ROOM_KIT.md).
 *
 * <p>In play, only this package's own classes run: {@link com.killclaude.rooms.RoomLibrary} reads
 * baked metadata and {@link com.killclaude.rooms.RoomStamper} stamps baked structures.
 *
 * <p>Levels are newer than that and built by code at run time: {@code sculpt} (volumes, shapes, noise),
 * {@code style} (pieces and palettes), {@code level} (a level and its life during a run) and
 * {@code content.onboarding} (the levels of layer 1).
 *
 * <p>The other subpackages are the authoring side of baked rooms and run only in the bake ({@code gradlew roomBake}):
 * {@code kit} (layer kits: materials, wall pieces, floors, ceilings, props), {@code shell} (the
 * shell generator), {@code def} (the room file API and the room index), {@code content} (the rooms)
 * and {@code bake} (canvas, structure writer, checks, review renders).
 */
package com.killclaude.rooms;
