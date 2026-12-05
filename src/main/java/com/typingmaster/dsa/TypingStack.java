package com.typingmaster.dsa;

import java.util.EmptyStackException;

/**
 * Stack Data Structure:
 * Explicitly used to implement Undo Typing functionality.
 * Every character typed by the user is pushed onto the stack.
 * When the user triggers Undo (Backspace / Ctrl+Z / Undo button),
 * the top action is popped from the stack, allowing the engine to
 * restore character state, rewind cursor, and adjust error frequencies.
 */
public class TypingStack<T> {
    private Object[] data;
    private int top;
    private static final int INITIAL_CAPACITY = 32;

    public TypingStack() {
        this.data = new Object[INITIAL_CAPACITY];
        this.top = -1;
    }

    public void push(T item) {
        if (top == data.length - 1) {
            resize(data.length * 2);
        }
        data[++top] = item;
    }

    @SuppressWarnings("unchecked")
    public T pop() {
        if (isEmpty()) {
            throw new EmptyStackException();
        }
        T item = (T) data[top];
        data[top--] = null; // Prevent memory leak
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new EmptyStackException();
        }
        return (T) data[top];
    }

    public boolean isEmpty() {
        return top == -1;
    }

    public int size() {
        return top + 1;
    }

    public void clear() {
        for (int i = 0; i <= top; i++) {
            data[i] = null;
        }
        top = -1;
    }

    private void resize(int newCapacity) {
        Object[] newData = new Object[newCapacity];
        System.arraycopy(data, 0, newData, 0, top + 1);
        data = newData;
    }
}

