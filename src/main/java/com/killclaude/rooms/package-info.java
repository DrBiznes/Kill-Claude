/**
 * Rooms (docs/ROOM_KIT.md).
 *
 * <p>In play, only this package's own classes run: {@link com.killclaude.rooms.RoomLibrary} reads
 * baked metadata and {@link com.killclaude.rooms.RoomStamper} stamps baked structures.
 *
 * <p>The subpackages are the authoring side and run only in the bake ({@code gradlew roomBake}):
 * {@code kit} (layer kits: materials, wall pieces, floors, ceilings, props), {@code shell} (the
 * shell generator), {@code def} (the room file API and the room index), {@code content} (the rooms)
 * and {@code bake} (canvas, structure writer, checks, review renders).
 */
package com.killclaude.rooms;
