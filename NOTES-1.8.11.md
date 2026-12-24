# 1.8.11 · First arrival on a dedicated server

Install one matching build on each side of the 1.1.0 candidate. Keep the dependencies and pack changes listed in [1.8.10](NOTES-1.8.10.md).

After an asynchronous landing succeeds, reset the connection's movement reference at the server-accepted position. This leaves the normal movement checks, world border, permissions and search rules in place. In a loopback test with an empty operator list, the initial trip to Shanghai produced three movement warnings on 1.8.10 and none in the two subsequent runs. Each player file recorded the same personal spawn (23037, 63, -9350), full health and 300 air.

With TFC Eratosthenes loaded, three specific INFO formats from the TFC region point logger can produce tens of thousands of lines per visit. At a normal server stop, report the count and first example for each of land, island and mountain. The final test reported 29,968, 2,972 and 2,337 in three lines. Other formats, exceptions and higher levels pass through. The filter runs only when that mod is present. To see every point, add the JVM option -Dtfcr.verboseProjection=true before launch. On a crash, normal shutdown summaries can be lost.

The measured benefit is smaller logs and removal of transient movement warnings. The client and server shared a four-core machine. They still fell behind during the first terrain loads. The JFR sample does not separate the effects of disk caching, concurrent work or world generation. Do not use this as a TPS benchmark.
