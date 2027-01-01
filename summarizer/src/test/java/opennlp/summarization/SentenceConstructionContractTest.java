// SPDX-License-Identifier: Apache-2.0
package opennlp.summarization;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regression contracts for safe base-state initialization and retained virtual setters. */
class SentenceConstructionContractTest {

  private static final String INITIAL_SENTENCE = "alpha beta";
  private static final String UPDATED_SENTENCE = "alpha beta gamma";

  @Test
  void constructorInitializesStateWithoutCallingSubclassSetters() {
    RecordingSentence sentence = new RecordingSentence();

    assertEquals(17, sentence.getSentId());
    assertEquals(3, sentence.getParagraph());
    assertEquals(4, sentence.getParaPos());
    assertEquals(INITIAL_SENTENCE, sentence.getStringVal());
    assertEquals(2, sentence.getWordCount());
    assertEquals(0, sentence.setterCalls());
  }

  @Test
  void explicitSettersRetainVirtualDispatchAndWordCount() {
    RecordingSentence sentence = new RecordingSentence();

    sentence.setParagraph(5);
    sentence.setParaPos(6);
    sentence.setStringVal(UPDATED_SENTENCE);

    assertEquals(3, sentence.setterCalls());
    assertEquals(5, sentence.getParagraph());
    assertEquals(6, sentence.getParaPos());
    assertEquals(UPDATED_SENTENCE, sentence.getStringVal());
    assertEquals(3, sentence.getWordCount());
  }

  private static final class RecordingSentence extends Sentence {
    private final String initialized;
    private int setterCalls;

    private RecordingSentence() {
      super(17, INITIAL_SENTENCE, 3, 4);
      initialized = "ready";
    }

    @Override
    public void setParagraph(int paragraph) {
      recordSetterCall();
      super.setParagraph(paragraph);
    }

    @Override
    public void setParaPos(int paraPos) {
      recordSetterCall();
      super.setParaPos(paraPos);
    }

    @Override
    public void setStringVal(String stringVal) {
      recordSetterCall();
      super.setStringVal(stringVal);
    }

    private int setterCalls() {
      return setterCalls;
    }

    private void recordSetterCall() {
      if (initialized == null) {
        throw new IllegalStateException("Setter dispatched before subclass construction");
      }
      setterCalls++;
    }
  }
}
