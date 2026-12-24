# 1.8.4 — JEI ingredient aliases

Add jei-1.21.1-neoforge-19.76.1.484.jar to the previous compile-only libraries in libs/. This is a client-only compatibility hook for Create Electro Energetics 1.1.1. That build calls a moved JEI implementation class during alias registration. Keep its four search terms for the seven registered items via the JEI API, omitting the duplicate three-phase brush registration. Remove this hook when updating to an upstream build using the public API.

Two cold client launches with JEI 19.76.1.484 finished alias registration without the former NoClassDefFoundError. The independent Copycats EMI reload race can still occur on this build.
