/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import {ISubscribedAncestorFolder} from '../types/AssetType';
import {storeSelectedFolder} from '../utils/selectedFolderStorage';

export default function SubscribedAncestorFolderLink({
	baseFolderViewURL,
	subscribedAncestorFolder,
}: {
	baseFolderViewURL: string;
	subscribedAncestorFolder: ISubscribedAncestorFolder;
}) {
	const {id, parentObjectEntryFolderId, title} = subscribedAncestorFolder;

	return (
		<a
			className="text-decoration-underline"
			href={`${baseFolderViewURL}${parentObjectEntryFolderId ?? id}`}
			onClick={() => {
				if (parentObjectEntryFolderId) {
					storeSelectedFolder({id, parentObjectEntryFolderId, title});
				}
			}}
		>
			{title}
		</a>
	);
}
