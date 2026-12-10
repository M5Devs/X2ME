/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2015-2016 Nickolay Savchenko
 * Copyright 2017-2018 Nikita Shakarun
 * Copyright 2022-2023 Arman Jussupgaliyev
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * MODIFIED FOR X2ME: removed Android Intent/Log/AppItem dependencies and the
 * J2ME-Loader launcher integration. Lifecycle state is tracked locally so the
 * class can run on miniJVM without an Android runtime.
 */

package javax.microedition.midlet;

import java.util.Hashtable;
import java.util.Map;

import javax.microedition.lcdui.Display;

public abstract class MIDlet {
	private static Map<String, String> properties = new Hashtable<String, String>();

	private boolean destroyed;
	private boolean paused;

	protected MIDlet() {
		Display.getDisplay(this);
	}

	public static void initProps(Map<String, String> p) {
		properties = p != null ? p : new Hashtable<String, String>();
	}

	public String getAppProperty(String key) {
		return properties.get(key);
	}

	public final boolean platformRequest(String url) {
		return false;
	}

	public final void notifyDestroyed() {
		destroyed = true;
		x2me.port.Native.log("[x2me] MIDlet.notifyDestroyed");
		Display.getDisplay(this).requestQuit();
	}

	public final void notifyPaused() {
		paused = true;
	}

	public final boolean isDestroyed() {
		return destroyed;
	}

	public final boolean isPaused() {
		return paused;
	}

	public final void resumeRequest() {
		paused = false;
	}

	public abstract void startApp() throws MIDletStateChangeException;

	public abstract void pauseApp();

	public abstract void destroyApp(boolean unconditional) throws MIDletStateChangeException;
}
