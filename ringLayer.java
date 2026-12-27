// ringLayer: a small single-layer heating example for COMSOL Multiphysics
//
// A round plate carries one thin ring-shaped layer. A laser runs once around the ring.
// The model shows how the layer heats up, melts and cools down.
//
// HOW TO USE
//   1. Open COMSOL with a blank model (this method DELETES what is already in the model).
//   2. Developer > New Method, name it ringLayer, paste this text, run it.
//   3. It builds the model, solves it, and makes one table and one plot.
//   Needs the Heat Transfer Module.
//
// WHAT IS LEFT OUT (to keep it simple)
//   - The layer is already in place and dense when the laser starts (no powder, no feeding).
//   - Constant material values. They are round, aluminium-like numbers, not data for a real alloy.
//   - No latent heat, melt flow, evaporation or radiation.
//   This is a teaching example. It has not been compared with an experiment.

// ===== Start clean =====
for (String s : model.study().tags()) model.study().remove(s);
for (String s : model.sol().tags()) model.sol().remove(s);
for (String s : model.result().numerical().tags()) model.result().numerical().remove(s);
for (String s : model.result().table().tags()) model.result().table().remove(s);
for (String s : model.result().tags()) model.result().remove(s);
for (String s : model.component().tags()) model.component().remove(s);

// ===== Inputs: change these numbers to experiment =====
model.param().set("R_plate", "15[mm]", "Plate radius");
model.param().set("H_plate", "5[mm]", "Plate thickness");
model.param().set("R_ring", "5[mm]", "Radius of the laser path");
model.param().set("W_ring", "1.5[mm]", "Layer width");
model.param().set("H_ring", "0.5[mm]", "Layer thickness");
model.param().set("P_laser", "800[W]", "Laser power");
model.param().set("absorb", "0.4", "Fraction of the power absorbed");
model.param().set("r_spot", "0.6[mm]", "Laser spot radius (1/e^2)");
model.param().set("speed", "10[mm/s]", "Laser speed");
model.param().set("t_on", "2*pi*R_ring/speed", "Time for one turn");
model.param().set("t_ramp", "0.1[s]", "Soft start and soft stop of the laser");
model.param().set("T_room", "25[degC]", "Room and starting temperature");
model.param().set("T_melt", "650[degC]", "Melting temperature");
model.param().set("h_air", "15[W/(m^2*K)]", "Cooling by air");
model.param().set("h_table", "1000[W/(m^2*K)]", "Extra cooling where the plate touches the table");

// ===== Shape =====
model.component().create("comp1", true);
ModelNode c = model.component("comp1");
c.geom().create("geom1", 3);
GeomSequence shape = c.geom("geom1");
shape.lengthUnit("mm");
shape.create("plate", "Cylinder");
shape.feature("plate").set("r", "R_plate");
shape.feature("plate").set("h", "H_plate");
shape.feature("plate").set("pos", new String[]{"0", "0", "-H_plate"});
shape.create("outer", "Cylinder");
shape.feature("outer").set("r", "R_ring+W_ring/2");
shape.feature("outer").set("h", "H_ring");
shape.create("hole", "Cylinder");
shape.feature("hole").set("r", "R_ring-W_ring/2");
shape.feature("hole").set("h", "H_ring");
shape.create("ring", "Difference");
shape.feature("ring").selection("input").set("outer");
shape.feature("ring").selection("input2").set("hole");
shape.run();

// ===== Named parts, found by their height =====
c.selection().create("ringVolume", "Box");
c.selection("ringVolume").set("entitydim", 3);
c.selection("ringVolume").set("zmin", "-0.01[mm]");
c.selection("ringVolume").set("condition", "inside");
c.selection().create("ringTop", "Box");
c.selection("ringTop").set("entitydim", 2);
c.selection("ringTop").set("zmin", "H_ring-0.01[mm]");
c.selection("ringTop").set("condition", "inside");
c.selection().create("plateBottom", "Box");
c.selection("plateBottom").set("entitydim", 2);
c.selection("plateBottom").set("zmax", "-H_plate+0.01[mm]");
c.selection("plateBottom").set("condition", "inside");

// ===== Laser: a round spot that moves on a circle =====
c.variable().create("laser");
c.variable("laser").set("theta", "speed/R_ring*min(t,t_on)", "Angle travelled [rad]");
c.variable("laser").set("x_spot", "R_ring*cos(theta)", "Spot centre, x");
c.variable("laser").set("y_spot", "R_ring*sin(theta)", "Spot centre, y");
c.variable("laser").set("laser_on", "max(min(min(t/t_ramp,(t_on-t)/t_ramp),1),0)", "0 = off, 1 = full power");
c.variable("laser").set("q_laser", "laser_on*2*absorb*P_laser/(pi*r_spot^2)*exp(-2*((x-x_spot)^2+(y-y_spot)^2)/r_spot^2)", "Absorbed heat flux");

// ===== Material =====
c.material().create("metal", "Common");
c.material("metal").label("Aluminium-like metal (round numbers)");
c.material("metal").propertyGroup("def").set("thermalconductivity", new String[]{"150[W/(m*K)]"});
c.material("metal").propertyGroup("def").set("density", new String[]{"2700[kg/m^3]"});
c.material("metal").propertyGroup("def").set("heatcapacity", new String[]{"900[J/(kg*K)]"});

// ===== Heat transfer =====
c.physics().create("ht", "HeatTransfer", "geom1");
c.physics("ht").feature("init1").set("Tinit", "T_room");
c.physics("ht").create("laserHeat", "HeatFluxBoundary", 2);
c.physics("ht").feature("laserHeat").selection().named("ringTop");
c.physics("ht").feature("laserHeat").set("q0_input", "q_laser");
c.physics("ht").create("airCooling", "HeatFluxBoundary", 2);
c.physics("ht").feature("airCooling").selection().all();
c.physics("ht").feature("airCooling").set("q0_input", "h_air*(T_room-T)");
c.physics("ht").create("tableCooling", "HeatFluxBoundary", 2);
c.physics("ht").feature("tableCooling").selection().named("plateBottom");
c.physics("ht").feature("tableCooling").set("q0_input", "h_table*(T_room-T)");

// ===== Mesh: small elements in the ring, larger ones far away =====
c.mesh().create("mesh1");
MeshSequence net = c.mesh("mesh1");
net.feature("size").set("custom", "on");
net.feature("size").set("hmax", "2[mm]");
net.feature("size").set("hmin", "0.1[mm]");
net.feature("size").set("hgrad", "1.3");
net.create("tets", "FreeTet");
net.feature("tets").create("fine", "Size");
net.feature("tets").feature("fine").selection().geom("geom1", 3);
net.feature("tets").feature("fine").selection().named("ringVolume");
net.feature("tets").feature("fine").set("custom", "on");
net.feature("tets").feature("fine").set("hmaxactive", true);
net.feature("tets").feature("fine").set("hmax", "0.25[mm]");
net.run();

// ===== Solve: one turn (about 3.1 s) and cooling until 8 s =====
model.study().create("std1");
model.study("std1").create("time", "Transient");
model.study("std1").feature("time").set("tlist", "range(0,0.1,8)");
model.study("std1").createAutoSequences("all");
model.sol("sol1").feature("t1").set("tstepsbdf", "intermediate");
model.sol("sol1").feature("t1").set("maxstepconstraintbdf", "const");
model.sol("sol1").feature("t1").set("maxstepbdf", "0.02[s]");   // the spot moves 0.2 mm per step
model.sol("sol1").runAll();

// ===== Results =====
model.result().table().create("tbl1", "Table");
model.result().numerical().create("hottest", "MaxVolume");
model.result().numerical("hottest").selection().all();
model.result().numerical("hottest").set("expr", new String[]{"T"});
model.result().numerical("hottest").set("unit", new String[]{"degC"});
model.result().numerical("hottest").set("descr", new String[]{"Highest temperature"});
model.result().numerical("hottest").set("table", "tbl1");
model.result().numerical("hottest").setResult();
model.result().numerical().create("melted", "IntVolume");
model.result().numerical("melted").selection().all();
model.result().numerical("melted").set("expr", new String[]{"T>T_melt"});
model.result().numerical("melted").set("unit", new String[]{"mm^3"});
model.result().numerical("melted").set("descr", new String[]{"Volume above the melting temperature"});
model.result().numerical("melted").set("table", "tbl1");
model.result().numerical("melted").appendResult();

model.result().create("view", "PlotGroup3D");
model.result("view").label("Temperature after half a turn");
model.result("view").set("looplevel", new int[]{17});            // output 17 is t = 1.6 s
model.result("view").create("surf1", "Surface");
model.result("view").feature("surf1").set("expr", "T");
model.result("view").feature("surf1").set("unit", "degC");
model.result("view").run();
