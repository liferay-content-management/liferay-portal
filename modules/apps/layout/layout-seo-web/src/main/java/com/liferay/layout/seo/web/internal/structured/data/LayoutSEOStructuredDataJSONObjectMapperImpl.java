/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.seo.web.internal.structured.data;

import com.liferay.document.library.helper.DLURLHelper;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.BooleanInfoFieldType;
import com.liferay.info.field.type.DateInfoFieldType;
import com.liferay.info.field.type.DateTimeInfoFieldType;
import com.liferay.info.field.type.FileInfoFieldType;
import com.liferay.info.field.type.HTMLInfoFieldType;
import com.liferay.info.field.type.ImageInfoFieldType;
import com.liferay.info.field.type.InfoFieldType;
import com.liferay.info.field.type.NumberInfoFieldType;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.form.InfoForm;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.type.KeyLocalizedLabelPair;
import com.liferay.info.type.WebImage;
import com.liferay.layout.seo.provider.LayoutSEOStructuredDataProvider;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataJSONObjectMapper;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataProperty;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataType;
import com.liferay.layout.seo.structured.data.LayoutSEOStructuredDataTypeRegistry;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HtmlParserUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mikel Lorza
 */
@Component(service = LayoutSEOStructuredDataJSONObjectMapper.class)
public class LayoutSEOStructuredDataJSONObjectMapperImpl
	implements LayoutSEOStructuredDataJSONObjectMapper {

	@Override
	public JSONObject toJSONObject(
			long classPK, String data, InfoItemFieldValues infoItemFieldValues,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, ThemeDisplay themeDisplay, String url)
		throws Exception {

		JSONObject dataJSONObject = _jsonFactory.createJSONObject(data);

		LayoutSEOStructuredDataType layoutSEOStructuredDataType =
			_layoutSEOStructuredDataTypeRegistry.getLayoutSEOStructuredDataType(
				dataJSONObject.getString("type"));

		if (layoutSEOStructuredDataType == null) {
			return null;
		}

		JSONObject structuredDataJSONObject = JSONUtil.put(
			"@context", "https://schema.org"
		).put(
			"@type", layoutSEOStructuredDataType.getName()
		);

		_putProperties(
			classPK, infoItemFieldValues, structuredDataJSONObject,
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties(),
			layoutSEOStructuredDataProvider, locale,
			dataJSONObject.getJSONArray("structuredDataProperties"),
			themeDisplay, layoutSEOStructuredDataType.getName());
		_putSystemProperties(
			classPK, infoItemFieldValues, structuredDataJSONObject,
			layoutSEOStructuredDataType.getLayoutSEOStructuredDataProperties(),
			layoutSEOStructuredDataProvider, locale, themeDisplay, url);

		return structuredDataJSONObject;
	}

	@Override
	public JSONObject toSampleJSONObject(
			long classPK, String data, InfoForm infoForm,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, ThemeDisplay themeDisplay)
		throws Exception {

		JSONObject dataJSONObject = _jsonFactory.createJSONObject(data);

		InfoItemFieldValues.Builder builder = InfoItemFieldValues.builder();

		_addSampleInfoFieldValues(
			builder, new HashSet<>(), infoForm, locale, StringPool.BLANK,
			_structuredDataSamplesJSONObject.getJSONObject(
				dataJSONObject.getString("type")),
			dataJSONObject.getJSONArray("structuredDataProperties"));

		builder.infoFieldValue(
			_getSampleInfoFieldValue("author", "Jane Doe")
		).infoFieldValue(
			_getSampleInfoFieldValue(
				"displayDate", Date.from(Instant.parse("2026-11-05T08:00:00Z")))
		).infoFieldValue(
			_getSampleInfoFieldValue(
				"modifiedDate",
				Date.from(Instant.parse("2026-11-12T16:20:00Z")))
		);

		return toJSONObject(
			classPK, data, builder.build(), layoutSEOStructuredDataProvider,
			locale, themeDisplay, "https://www.example.com/web/site/sample");
	}

	@Activate
	protected void activate() throws Exception {
		_structuredDataSamplesJSONObject = _jsonFactory.createJSONObject(
			StringUtil.read(
				getClass(), "dependencies/structured-data-samples.json"));
	}

	private void _addSampleInfoFieldValues(
		InfoItemFieldValues.Builder builder, Set<String> fieldKeys,
		InfoForm infoForm, Locale locale, String path,
		JSONObject samplesJSONObject,
		JSONArray structuredDataPropertiesJSONArray) {

		if (structuredDataPropertiesJSONArray == null) {
			return;
		}

		for (int i = 0; i < structuredDataPropertiesJSONArray.length(); i++) {
			JSONObject structuredDataPropertyJSONObject =
				structuredDataPropertiesJSONArray.getJSONObject(i);

			String propertyPath =
				path + structuredDataPropertyJSONObject.getString("name");

			if (structuredDataPropertyJSONObject.has(
					"structuredDataProperties")) {

				_addSampleInfoFieldValues(
					builder, fieldKeys, infoForm, locale,
					propertyPath + StringPool.PERIOD, samplesJSONObject,
					structuredDataPropertyJSONObject.getJSONArray(
						"structuredDataProperties"));

				continue;
			}

			String fieldKey = structuredDataPropertyJSONObject.getString(
				"fieldKey");

			if (Validator.isNull(fieldKey) || !fieldKeys.add(fieldKey)) {
				continue;
			}

			InfoField<?> infoField = infoForm.getInfoField(fieldKey);

			if (infoField == null) {
				continue;
			}

			Object sample = null;

			if (samplesJSONObject != null) {
				sample = samplesJSONObject.get(propertyPath);
			}

			builder.infoFieldValue(
				new InfoFieldValue<>(
					(InfoField<InfoFieldType>)infoField,
					_getSampleValue(infoField, locale, sample)));
		}
	}

	private String _getAbsoluteURL(ThemeDisplay themeDisplay, String url) {
		if (url.startsWith("http")) {
			return url;
		}

		return themeDisplay.getPortalURL() + url;
	}

	private Object _getAllowedValue(
		LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty,
		Object value) {

		List<String> allowedValues =
			layoutSEOStructuredDataProperty.getAllowedValues();

		if (allowedValues.isEmpty() || (value == null)) {
			return value;
		}

		String chars = StringUtil.extractChars(String.valueOf(value));

		for (String allowedValue : allowedValues) {
			if (StringUtil.equalsIgnoreCase(
					StringUtil.extractChars(allowedValue), chars)) {

				return allowedValue;
			}
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				StringBundler.concat(
					"Skipping property ",
					layoutSEOStructuredDataProperty.getName(), " with value ",
					value, " that is not allowed"));
		}

		return null;
	}

	private String _getDateTime(
		long classPK, String infoFieldName,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		LocalDateTime localDateTime, ThemeDisplay themeDisplay) {

		String timeZoneId = layoutSEOStructuredDataProvider.getTimeZoneId(
			classPK, infoFieldName, themeDisplay.getUser());

		if (timeZoneId == null) {
			return null;
		}

		ZonedDateTime zonedDateTime = localDateTime.atZone(
			ZoneId.of(timeZoneId));

		return _toDateString(Date.from(zonedDateTime.toInstant()));
	}

	private Object _getFieldValue(
			long classPK, String infoFieldName,
			InfoItemFieldValues infoItemFieldValues,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, String name, ThemeDisplay themeDisplay, String type)
		throws Exception {

		InfoFieldValue<Object> infoFieldValue =
			infoItemFieldValues.getInfoFieldValue(infoFieldName);

		if (infoFieldValue == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Skipping property ", name, " mapped to missing field ",
						infoFieldName));
			}

			return null;
		}

		Object value = infoFieldValue.getValue(locale);

		if (value == null) {
			return null;
		}

		InfoField<?> infoField = infoFieldValue.getInfoField();

		if (infoField.getInfoFieldType() instanceof HTMLInfoFieldType) {
			if (Objects.equals(name, "description") &&
				Objects.equals(type, "JobPosting")) {

				return _getString(value);
			}

			return _getString(
				HtmlParserUtil.extractText(String.valueOf(value)));
		}

		if (infoField.getInfoFieldType() instanceof FileInfoFieldType ||
			infoField.getInfoFieldType() instanceof ImageInfoFieldType) {

			if (value instanceof WebImage) {
				WebImage webImage = (WebImage)value;

				return _getAbsoluteURL(themeDisplay, webImage.getURL());
			}

			long fileEntryId = GetterUtil.getLong(value);

			if (fileEntryId == 0) {
				return null;
			}

			FileEntry fileEntry = _dlAppLocalService.fetchFileEntry(
				fileEntryId);

			if (fileEntry == null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						StringBundler.concat(
							"Skipping property ", name,
							" mapped to missing file entry ", fileEntryId));
				}

				return null;
			}

			return _getAbsoluteURL(
				themeDisplay,
				_dlURLHelper.getPreviewURL(
					fileEntry, fileEntry.getFileVersion(), themeDisplay,
					StringPool.BLANK));
		}

		if (value instanceof Collection) {
			JSONArray jsonArray = JSONUtil.toJSONArray(
				(Collection<?>)value, this::_getValue);

			if (jsonArray.length() == 0) {
				return null;
			}

			if (jsonArray.length() == 1) {
				return jsonArray.get(0);
			}

			return jsonArray;
		}

		if ((value instanceof Date) &&
			(infoField.getInfoFieldType() instanceof DateInfoFieldType)) {

			Date date = (Date)value;

			return String.valueOf(
				LocalDate.ofInstant(date.toInstant(), ZoneOffset.UTC));
		}

		if (value instanceof LocalDateTime) {
			String dateTime = _getDateTime(
				classPK, infoFieldName, layoutSEOStructuredDataProvider,
				(LocalDateTime)value, themeDisplay);

			if (dateTime != null) {
				return dateTime;
			}
		}

		return _getValue(value);
	}

	private LayoutSEOStructuredDataProperty _getLayoutSEOStructuredDataProperty(
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		String name) {

		for (LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty :
				layoutSEOStructuredDataProperties) {

			if (Objects.equals(
					layoutSEOStructuredDataProperty.getName(), name)) {

				return layoutSEOStructuredDataProperty;
			}
		}

		return null;
	}

	private InfoFieldValue<Object> _getSampleInfoFieldValue(
		String name, Object value) {

		return new InfoFieldValue<>(
			InfoField.builder(
			).infoFieldType(
				TextInfoFieldType.INSTANCE
			).namespace(
				StringPool.BLANK
			).name(
				name
			).build(),
			value);
	}

	private Object _getSampleValue(
		InfoField<?> infoField, Locale locale, Object sample) {

		InfoFieldType infoFieldType = infoField.getInfoFieldType();

		if (infoFieldType instanceof BooleanInfoFieldType) {
			return true;
		}

		if (infoFieldType instanceof DateInfoFieldType) {
			return Date.from(Instant.parse("2026-12-24T00:00:00Z"));
		}

		if (infoFieldType instanceof DateTimeInfoFieldType) {
			return LocalDateTime.parse("2026-12-24T19:30:00");
		}

		if (infoFieldType instanceof FileInfoFieldType ||
			infoFieldType instanceof ImageInfoFieldType) {

			return new WebImage("https://www.example.com/images/sample.jpg");
		}

		if (infoFieldType instanceof NumberInfoFieldType) {
			if (sample instanceof Number) {
				return sample;
			}

			return 1;
		}

		String text = infoField.getLabel(locale);

		if (sample != null) {
			text = String.valueOf(sample);
		}

		if (infoFieldType instanceof HTMLInfoFieldType) {
			return StringBundler.concat("<p>", text, "</p>");
		}

		return text;
	}

	private String _getString(Object value) {
		if (value == null) {
			return null;
		}

		String string = String.valueOf(value);

		if (Validator.isBlank(string)) {
			return null;
		}

		return string;
	}

	private Object _getSystemPropertyValue(
		long classPK, InfoItemFieldValues infoItemFieldValues,
		LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		Locale locale, ThemeDisplay themeDisplay, String url) {

		String name = layoutSEOStructuredDataProperty.getName();

		if (Objects.equals(name, "author")) {
			String author = _getString(
				_getSystemValue("author", infoItemFieldValues));

			if (author == null) {
				return null;
			}

			return JSONUtil.put(
				"@type", layoutSEOStructuredDataProperty.getType()
			).put(
				"name", author
			);
		}

		if (Objects.equals(name, "dateModified")) {
			Object modifiedDate = _getSystemValue(
				"modifiedDate", infoItemFieldValues);

			if (modifiedDate instanceof Date) {
				return _toDateString((Date)modifiedDate);
			}

			return null;
		}

		if (Objects.equals(name, "datePublished")) {
			Object displayDate = _getSystemValue(
				"displayDate", infoItemFieldValues);

			if (displayDate instanceof Date) {
				return _toDateString((Date)displayDate);
			}

			if (displayDate instanceof LocalDateTime) {
				String dateTime = _getDateTime(
					classPK, "displayDate", layoutSEOStructuredDataProvider,
					(LocalDateTime)displayDate, themeDisplay);

				if (dateTime != null) {
					return dateTime;
				}
			}

			Object createDate = _getSystemValue(
				"createDate", infoItemFieldValues);

			if (createDate instanceof Date) {
				return _toDateString((Date)createDate);
			}

			return null;
		}

		if (Objects.equals(name, "inLanguage")) {
			return LocaleUtil.toW3cLanguageId(locale);
		}

		if (Objects.equals(name, "url")) {
			return url;
		}

		return null;
	}

	private Object _getSystemValue(
		String infoFieldName, InfoItemFieldValues infoItemFieldValues) {

		InfoFieldValue<Object> infoFieldValue =
			infoItemFieldValues.getInfoFieldValue(infoFieldName);

		if (infoFieldValue == null) {
			return null;
		}

		return infoFieldValue.getValue();
	}

	private Object _getValue(Object value) {
		if (value instanceof Boolean || value instanceof Number) {
			return value;
		}

		if (value instanceof Date) {
			return _toDateString((Date)value);
		}

		if (value instanceof KeyLocalizedLabelPair) {
			KeyLocalizedLabelPair keyLocalizedLabelPair =
				(KeyLocalizedLabelPair)value;

			return _getString(keyLocalizedLabelPair.getKey());
		}

		if (value instanceof LocalDate) {
			return String.valueOf(value);
		}

		if (value instanceof LocalDateTime) {
			LocalDateTime localDateTime = (LocalDateTime)value;

			return DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(
				localDateTime.truncatedTo(ChronoUnit.SECONDS));
		}

		return _getString(value);
	}

	private void _putProperties(
			long classPK, InfoItemFieldValues infoItemFieldValues,
			JSONObject jsonObject,
			List<LayoutSEOStructuredDataProperty>
				layoutSEOStructuredDataProperties,
			LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
			Locale locale, JSONArray structuredDataPropertiesJSONArray,
			ThemeDisplay themeDisplay, String type)
		throws Exception {

		if (structuredDataPropertiesJSONArray == null) {
			return;
		}

		for (int i = 0; i < structuredDataPropertiesJSONArray.length(); i++) {
			JSONObject structuredDataPropertyJSONObject =
				structuredDataPropertiesJSONArray.getJSONObject(i);

			String name = structuredDataPropertyJSONObject.getString("name");

			LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty =
				_getLayoutSEOStructuredDataProperty(
					layoutSEOStructuredDataProperties, name);

			if ((layoutSEOStructuredDataProperty == null) ||
				layoutSEOStructuredDataProperty.isSystem()) {

				if (_log.isDebugEnabled()) {
					_log.debug("Skipping invalid property " + name);
				}

				continue;
			}

			if (structuredDataPropertyJSONObject.has(
					"structuredDataProperties")) {

				JSONObject childJSONObject = JSONUtil.put(
					"@type", layoutSEOStructuredDataProperty.getType());

				_putProperties(
					classPK, infoItemFieldValues, childJSONObject,
					layoutSEOStructuredDataProperty.
						getLayoutSEOStructuredDataProperties(),
					layoutSEOStructuredDataProvider, locale,
					structuredDataPropertyJSONObject.getJSONArray(
						"structuredDataProperties"),
					themeDisplay, layoutSEOStructuredDataProperty.getType());

				if (childJSONObject.length() > 1) {
					jsonObject.put(name, childJSONObject);
				}
			}
			else if (structuredDataPropertyJSONObject.has("value")) {
				jsonObject.put(
					name,
					_getAllowedValue(
						layoutSEOStructuredDataProperty,
						_getString(
							structuredDataPropertyJSONObject.getString(
								"value"))));
			}
			else {
				jsonObject.put(
					name,
					_getAllowedValue(
						layoutSEOStructuredDataProperty,
						_getFieldValue(
							classPK,
							structuredDataPropertyJSONObject.getString(
								"fieldKey"),
							infoItemFieldValues,
							layoutSEOStructuredDataProvider, locale, name,
							themeDisplay, type)));
			}
		}
	}

	private void _putSystemProperties(
		long classPK, InfoItemFieldValues infoItemFieldValues,
		JSONObject jsonObject,
		List<LayoutSEOStructuredDataProperty> layoutSEOStructuredDataProperties,
		LayoutSEOStructuredDataProvider layoutSEOStructuredDataProvider,
		Locale locale, ThemeDisplay themeDisplay, String url) {

		for (LayoutSEOStructuredDataProperty layoutSEOStructuredDataProperty :
				layoutSEOStructuredDataProperties) {

			if (!layoutSEOStructuredDataProperty.isSystem()) {
				continue;
			}

			jsonObject.put(
				layoutSEOStructuredDataProperty.getName(),
				_getSystemPropertyValue(
					classPK, infoItemFieldValues,
					layoutSEOStructuredDataProperty,
					layoutSEOStructuredDataProvider, locale, themeDisplay,
					url));
		}
	}

	private String _toDateString(Date date) {
		Instant instant = date.toInstant();

		return String.valueOf(instant.truncatedTo(ChronoUnit.SECONDS));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutSEOStructuredDataJSONObjectMapperImpl.class);

	@Reference
	private DLAppLocalService _dlAppLocalService;

	@Reference
	private DLURLHelper _dlURLHelper;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private LayoutSEOStructuredDataTypeRegistry
		_layoutSEOStructuredDataTypeRegistry;

	private JSONObject _structuredDataSamplesJSONObject;

}