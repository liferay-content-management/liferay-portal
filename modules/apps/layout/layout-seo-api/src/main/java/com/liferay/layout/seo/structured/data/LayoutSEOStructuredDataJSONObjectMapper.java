/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.structured.data;

import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.theme.ThemeDisplay;

import java.util.Locale;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Mikel Lorza
 */
@ProviderType
public interface LayoutSEOStructuredDataJSONObjectMapper {

	public JSONObject toJSONObject(
			long classPK, String data, InfoItemFieldValues infoItemFieldValues,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, ThemeDisplay themeDisplay, String url)
		throws Exception;

	public JSONObject toSampleJSONObject(
			long classPK, String data, InfoForm infoForm,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, ThemeDisplay themeDisplay)
		throws Exception;

}