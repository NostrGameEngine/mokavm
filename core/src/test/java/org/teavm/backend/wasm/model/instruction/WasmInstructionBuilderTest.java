/*
 *  Copyright 2026 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.backend.wasm.model.instruction;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import org.teavm.backend.wasm.model.WasmLocal;
import org.teavm.backend.wasm.model.WasmStructure;
import org.teavm.backend.wasm.model.WasmType;

public class WasmInstructionBuilderTest {
    @Test
    public void referenceSetAndGetPreservesPreciseLocalType() {
        var derivedType = new WasmStructure("Derived").getReference();
        var local = new WasmLocal(derivedType);
        var instructions = new WasmInstructionList();
        var builder = instructions.builder();
        builder.nullConst(derivedType).setLocal(local).getLocal(local);

        assertTrue(instructions.getLast() instanceof WasmTeeLocal);
        var inference = new WasmTypeInference();
        for (var instruction : instructions) {
            instruction.acceptVisitor(inference);
        }
        assertSame(derivedType, inference.typeStack.get(0));
    }

    @Test
    public void numericSetAndGetStillUsesTeeLocal() {
        var local = new WasmLocal(WasmType.INT32);
        var instructions = new WasmInstructionList();
        instructions.builder().i32Const(1).setLocal(local).getLocal(local);

        assertTrue(instructions.getLast() instanceof WasmTeeLocal);
        var inference = new WasmTypeInference();
        for (var instruction : instructions) {
            instruction.acceptVisitor(inference);
        }
        assertSame(WasmType.INT32, inference.typeStack.get(0));
    }

    @Test
    public void replacingAStoreDoesNotRetainThePreviousValueType() {
        var baseType = new WasmStructure("Base");
        var derivedType = new WasmStructure("Derived");
        derivedType.setSupertype(baseType);
        var local = new WasmLocal(baseType.getReference());
        var instructions = new WasmInstructionList();
        var builder = instructions.builder();
        builder.nullConst(derivedType.getReference()).setLocal(local);

        instructions.clear();
        builder.nullConst(baseType.getReference());
        instructions.add(new WasmSetLocal(local));
        builder.getLocal(local);

        var inference = new WasmTypeInference();
        for (var instruction : instructions) {
            instruction.acceptVisitor(inference);
        }
        assertSame(baseType.getReference(), inference.typeStack.get(0));
    }
}
