package io.github.iamnicknack.hid4java.ffm;

import java.lang.foreign.MemorySegment;

public interface DarwinHidApiLibrary extends HidrawHidApiLibrary {

  DarwinHidApiLibrary INSTANCE = new HidApiLibraryImpl();

  /**
   * Changes the behaviour of all further calls to {@link HidApiLibrary#hid_open(short, short, MemorySegment)}
   * or {@link HidApiLibrary#hid_open_path(MemorySegment)} to open devices in exclusive or non-exclusive mode.
   * <br>
   * Calling this function before {@link #hid_init()} or after {@link #hid_exit()} has no effect.
   *
   * @since hidapi 0.12.0
   * @param openExclusive When set to 0 - all further devices will be opened in non-exclusive mode.
   *                      Otherwise - all further devices will be opened in exclusive mode.
   */
  void hid_darwin_set_open_exclusive(int openExclusive);

}
