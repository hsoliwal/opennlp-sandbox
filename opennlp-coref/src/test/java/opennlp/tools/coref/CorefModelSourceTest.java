/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package opennlp.tools.coref;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CorefModelSourceTest {

  @Test
  void preservesForkSourceAndCache() {
    var mirror = AbstractCorefTest.modelSource(Path.of("home"), "nightlies");
    assertEquals("https://nightlies.apache.org/opennlp/models-1.5/", mirror.base());
    assertEquals(Path.of("home", ".opennlp"), mirror.directory());
  }

  @Test
  void isolatesUpstreamCache() {
    var mirror = AbstractCorefTest.modelSource(Path.of("home"), "sourceforge");
    assertEquals("https://downloads.sourceforge.net/project/opennlp/models-1.5/", mirror.base());
    assertEquals(Path.of("home", ".opennlp", "sourceforge"), mirror.directory());
  }

  @Test
  void usesSelectedCache() {
    var home = Path.of(System.getProperty("user.home"));
    var cache = home.resolve(".opennlp");
    if ("sourceforge".equals(System.getProperty("opennlp.coref.modelSource"))) {
      cache = cache.resolve("sourceforge");
    }
    assertEquals(cache, AbstractCorefTest.OPENNLP_DIR);
  }

  @Test
  void rejectsUnknownSources() {
    for (String source : new String[] {"", "file", "../", "https://example.invalid/"}) {
      assertThrows(IllegalArgumentException.class, () -> AbstractCorefTest.modelSource(Path.of("home"), source));
    }
  }
}
