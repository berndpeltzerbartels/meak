package test.page.core;

interface DragDropService {
    void play(long gameId, String from, String to);
    void move(String from, String to);
}
