/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 *
 * Derived from J2ME-Loader's AndroidRecordStoreManager (Apache-2.0):
 * storage moved from Android's private files dir to a per-suite directory
 * under ./rms/<suite>/ so records survive between runs on desktop.
 */

package javax.microedition.rms.impl;

import android.util.Log;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.microedition.rms.InvalidRecordIDException;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;
import javax.microedition.rms.RecordStoreNotFoundException;

import x2me.suite.SuiteContext;

public class FileRecordStoreManager implements RecordStoreManager {
	private static final String TAG = "RecordStore";

	private static final String HEADER_SUFFIX = ".rsh";
	private static final String RECORD_SUFFIX = ".rsr";

	private Map recordStores;

	@Override
	public String getName() {
		return "File record store";
	}

	private File dataDir() {
		File dir = new File(SuiteContext.getRmsDir());
		if (!dir.exists()) {
			dir.mkdirs();
		}
		return dir;
	}

	private synchronized void initializeIfNecessary() {
		if (recordStores == null) {
			recordStores = new HashMap();
			String[] list = dataDir().list();
			if (list != null) {
				for (int i = 0; i < list.length; i++) {
					String fileName = list[i];
					if (fileName.endsWith(HEADER_SUFFIX)) {
						recordStores.put(fileName.substring(0,
								fileName.length() - HEADER_SUFFIX.length()), null);
					}
				}
			}
		}
	}

	@Override
	public synchronized void deleteRecordStore(String recordStoreName) throws RecordStoreException {
		initializeIfNecessary();
		recordStoreName = sanitize(recordStoreName);
		Object value = recordStores.get(recordStoreName);
		if (value == null && !recordStores.containsKey(recordStoreName)) {
			throw new RecordStoreNotFoundException(recordStoreName);
		}
		if (value instanceof RecordStoreImpl && ((RecordStoreImpl) value).isOpen()) {
			throw new RecordStoreException();
		}

		File dir = dataDir();
		String prefix = recordStoreName + ".";
		String[] files = dir.list();
		if (files != null) {
			for (int i = 0; i < files.length; i++) {
				String name = files[i];
				if (name.startsWith(prefix)) {
					new File(dir, name).delete();
				}
			}
		}
		recordStores.remove(recordStoreName);
		Log.d(TAG, "RecordStore " + recordStoreName + " deleted");
	}

	@Override
	public synchronized RecordStore openRecordStore(String recordStoreName, boolean createIfNecessary)
			throws RecordStoreException {
		initializeIfNecessary();
		recordStoreName = sanitize(recordStoreName);

		Object value = recordStores.get(recordStoreName);
		if (value instanceof RecordStoreImpl && ((RecordStoreImpl) value).isOpen()) {
			((RecordStoreImpl) value).setOpen();
			return (RecordStoreImpl) value;
		}

		RecordStoreImpl recordStoreImpl;
		File headerFile = new File(dataDir(), recordStoreName + HEADER_SUFFIX);
		if (!headerFile.exists()) {
			if (!createIfNecessary) {
				throw new RecordStoreNotFoundException(recordStoreName);
			}
			recordStoreImpl = new RecordStoreImpl(this, recordStoreName);
			recordStoreImpl.setOpen();
			saveToDisk(recordStoreImpl, -1);
		} else try {
			DataInputStream in = new DataInputStream(new FileInputStream(headerFile));
			try {
				recordStoreImpl = new RecordStoreImpl(this);
				recordStoreImpl.readHeader(in);
				recordStoreImpl.setOpen();
			} finally {
				in.close();
			}
		} catch (IOException e) {
			Log.w(TAG, "openRecordStore: broken header " + headerFile, e);
			recordStoreImpl = new RecordStoreImpl(this, recordStoreName);
			recordStoreImpl.setOpen();
			saveToDisk(recordStoreImpl, -1);
		}

		recordStores.put(recordStoreName, recordStoreImpl);
		synchronized (recordStoreImpl.records) {
			File dir = dataDir();
			String prefix = recordStoreName + ".";
			String[] files = dir.list();
			if (files != null) {
				for (int i = 0; i < files.length; i++) {
					String name = files[i];
					if (!name.startsWith(prefix) || !name.endsWith(RECORD_SUFFIX)) {
						continue;
					}
					File file = new File(dir, name);
					try {
						DataInputStream in = new DataInputStream(new FileInputStream(file));
						try {
							recordStoreImpl.readRecord(in);
						} finally {
							in.close();
						}
					} catch (IOException e) {
						Log.w(TAG, "loadFromDisk: broken record " + file, e);
					}
				}
			}
		}
		Log.d(TAG, "RecordStore " + recordStoreName + " opened");
		return recordStoreImpl;
	}

	@Override
	public synchronized String[] listRecordStores() {
		initializeIfNecessary();
		if (recordStores.isEmpty()) {
			return null;
		}
		String[] result = new String[recordStores.size()];
		java.util.Iterator it = recordStores.keySet().iterator();
		int i = 0;
		while (it.hasNext()) {
			result[i++] = (String) it.next();
		}
		return result;
	}

	@Override
	public void deleteRecord(RecordStoreImpl recordStoreImpl, int recordId)
			throws RecordStoreException {
		deleteFromDisk(recordStoreImpl, recordId);
	}

	@Override
	public void loadRecord(RecordStoreImpl recordStoreImpl, int recordId)
			throws RecordStoreException {
		File file = new File(dataDir(), recordStoreImpl.getName() + "." + recordId + RECORD_SUFFIX);
		try {
			DataInputStream in = new DataInputStream(new FileInputStream(file));
			try {
				recordStoreImpl.readRecord(in);
			} finally {
				in.close();
			}
		} catch (FileNotFoundException e) {
			throw new InvalidRecordIDException();
		} catch (IOException e) {
			Log.e(TAG, "loadRecord: ERROR reading " + file, e);
		}
	}

	@Override
	public void saveRecord(RecordStoreImpl recordStoreImpl, int recordId)
			throws RecordStoreException {
		saveToDisk(recordStoreImpl, recordId);
	}

	private synchronized void deleteFromDisk(RecordStoreImpl recordStore, int recordId)
			throws RecordStoreException {
		writeHeader(recordStore);
		new File(dataDir(), recordStore.getName() + "." + recordId + RECORD_SUFFIX).delete();
	}

	private synchronized void saveToDisk(RecordStoreImpl recordStore, int recordId)
			throws RecordStoreException {
		writeHeader(recordStore);
		if (recordId != -1) {
			File file = new File(dataDir(),
					recordStore.getName() + "." + recordId + RECORD_SUFFIX);
			try {
				DataOutputStream out = new DataOutputStream(new FileOutputStream(file));
				try {
					recordStore.writeRecord(out, recordId);
				} finally {
					out.close();
				}
			} catch (IOException e) {
				Log.e(TAG, "saveToDisk: ERROR writing " + file, e);
				throw new RecordStoreException(e.getMessage());
			}
		}
	}

	private void writeHeader(RecordStoreImpl recordStore) throws RecordStoreException {
		File file = new File(dataDir(), recordStore.getName() + HEADER_SUFFIX);
		try {
			DataOutputStream out = new DataOutputStream(new FileOutputStream(file));
			try {
				recordStore.writeHeader(out);
			} finally {
				out.close();
			}
		} catch (IOException e) {
			Log.e(TAG, "saveToDisk: ERROR writing header " + file, e);
			throw new RecordStoreException(e.getMessage());
		}
	}

	@Override
	public int getSizeAvailable(RecordStoreImpl recordStoreImpl) {
		return 1024 * 1024;
	}

	private static String sanitize(String name) {
		if (name == null) {
			return "null";
		}
		StringBuffer out = new StringBuffer(name.length());
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (c == '/' || c == '\\' || c == ':' || c == '*' || c == '?'
					|| c == '"' || c == '<' || c == '>' || c == '|') {
				out.append('_');
			} else {
				out.append(c);
			}
		}
		return out.toString();
	}
}
