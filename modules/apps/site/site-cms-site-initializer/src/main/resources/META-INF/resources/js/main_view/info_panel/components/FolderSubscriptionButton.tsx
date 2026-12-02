/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import React, {useContext} from 'react';

import {FDS_EVENT_UPDATE_DISPLAY} from '../../../common/utils/constants';
import folderSubscriptionAction, {
	FolderSubscriptionActionId,
} from '../../props_transformer/actions/folderSubscriptionAction';
import {AssetTypeInfoPanelContext} from '../context';

const BUTTON_PROPS: Record<
	FolderSubscriptionActionId,
	{label: string; symbol: string}
> = {
	subscribe: {
		label: Liferay.Language.get('subscribe'),
		symbol: 'bell-on',
	},
	unsubscribe: {
		label: Liferay.Language.get('unsubscribe'),
		symbol: 'bell-off',
	},
};

const FolderSubscriptionButton = ({folderTitle}: {folderTitle: string}) => {
	const {actions, asset, dataSetId} = useContext(AssetTypeInfoPanelContext);

	const subscribedAncestorFolder =
		asset.inheritedSubscriptionObjectEntryFolderBrief;

	const actionId: FolderSubscriptionActionId =
		actions.unsubscribe || subscribedAncestorFolder
			? 'unsubscribe'
			: 'subscribe';

	const action = actions[actionId];

	if (!action && !subscribedAncestorFolder) {
		return null;
	}

	const {label, symbol} = BUTTON_PROPS[actionId];

	return (
		<ClayButtonWithIcon
			aria-label={label}
			borderless
			className="lfr-portal-tooltip"
			disabled={!action}
			displayType="secondary"
			monospaced
			onClick={() =>
				folderSubscriptionAction({
					actionId,
					folderTitle,
					refreshData: () =>
						Liferay.fire(FDS_EVENT_UPDATE_DISPLAY, {
							id: dataSetId,
						}),
					url: action.href,
				})
			}
			size="sm"
			symbol={symbol}
			title={label}
		/>
	);
};

export default FolderSubscriptionButton;
